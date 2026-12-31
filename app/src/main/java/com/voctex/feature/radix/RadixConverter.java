package com.voctex.feature.radix;

import androidx.annotation.NonNull;

import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/** 进制转换与字节/文本编解码纯逻辑工具类，支持任意长度整数进制互转与多格式字节编解码。 */
public final class RadixConverter {
    public static final int MIN_RADIX = 2;
    public static final int MAX_RADIX = 36;
    private static final int MAX_ASCII_PREVIEW_BYTES = 64;
    private static final Pattern DELIMITER = Pattern.compile("[\\s,;:\\-]+");
    private static final Pattern ESCAPED_HEX = Pattern.compile("\\\\[xX]");

    private RadixConverter() {}

    /** 页面工作模式：文本/字节编解码或数值进制互转。 */
    public enum Mode {
        TEXT,
        NUMBER
    }

    /** 文本与字节编解码模式的输入格式。 */
    public enum TextFormat {
        HEX,
        UTF8_STRING,
        ASCII,
        BINARY_BYTES,
        DECIMAL_BYTES,
        OCTAL_BYTES
    }

    /** 转换失败原因，供界面映射本地化提示。 */
    public enum ErrorCode {
        INVALID_RADIX,
        INVALID_NUMBER,
        INVALID_HEX,
        ODD_HEX_LENGTH,
        NON_ASCII_INPUT,
        INVALID_BINARY_BYTES,
        INVALID_DECIMAL_BYTES,
        INVALID_OCTAL_BYTES
    }

    /** 输入校验或解析失败时抛出的受检异常。 */
    public static final class ConversionException extends Exception {
        @NonNull
        public final ErrorCode code;

        public ConversionException(@NonNull ErrorCode code) {
            super(code.name());
            this.code = code;
        }
    }

    /** 数值进制转换结果，覆盖常用 2/8/10/16 进制、自定义进制与可选 ASCII 预览。 */
    public static final class NumberResult {
        @NonNull public final String binary;
        @NonNull public final String octal;
        @NonNull public final String decimal;
        @NonNull public final String hex;
        @NonNull public final String custom;
        public final int customRadix;
        @NonNull public final String asciiPreview;

        public NumberResult(@NonNull String binary, @NonNull String octal, @NonNull String decimal,
                            @NonNull String hex, @NonNull String custom, int customRadix,
                            @NonNull String asciiPreview) {
            this.binary = binary;
            this.octal = octal;
            this.decimal = decimal;
            this.hex = hex;
            this.custom = custom;
            this.customRadix = customRadix;
            this.asciiPreview = asciiPreview;
        }
    }

    /** 字节/文本编解码结果，同时输出 ASCII、UTF-8 字符串及各进制字节序列。 */
    public static final class TextResult {
        @NonNull public final byte[] bytes;
        @NonNull public final String ascii;
        public final boolean pureAscii;
        @NonNull public final String utf8;
        public final boolean validUtf8;
        @NonNull public final String hexSpaced;
        @NonNull public final String hexCompact;
        @NonNull public final String binaryBytes;
        @NonNull public final String decimalBytes;
        @NonNull public final String octalBytes;

        public TextResult(@NonNull byte[] bytes, @NonNull String ascii, boolean pureAscii,
                          @NonNull String utf8, boolean validUtf8,
                          @NonNull String hexSpaced, @NonNull String hexCompact,
                          @NonNull String binaryBytes, @NonNull String decimalBytes,
                          @NonNull String octalBytes) {
            this.bytes = bytes;
            this.ascii = ascii;
            this.pureAscii = pureAscii;
            this.utf8 = utf8;
            this.validUtf8 = validUtf8;
            this.hexSpaced = hexSpaced;
            this.hexCompact = hexCompact;
            this.binaryBytes = binaryBytes;
            this.decimalBytes = decimalBytes;
            this.octalBytes = octalBytes;
        }
    }

    /** 将任意长度整数从源进制转换为 2/8/10/16 进制和指定的自定义进制。 */
    @NonNull
    public static NumberResult convertNumber(@NonNull String rawInput, int sourceRadix,
                                             int customTargetRadix) throws ConversionException {
        if (sourceRadix < MIN_RADIX || sourceRadix > MAX_RADIX
                || customTargetRadix < MIN_RADIX || customTargetRadix > MAX_RADIX) {
            throw new ConversionException(ErrorCode.INVALID_RADIX);
        }
        String cleaned = stripNumberSeparators(rawInput);
        if (cleaned.isEmpty()) {
            throw new ConversionException(ErrorCode.INVALID_NUMBER);
        }
        boolean negative = false;
        if (cleaned.charAt(0) == '+' || cleaned.charAt(0) == '-') {
            negative = cleaned.charAt(0) == '-';
            cleaned = cleaned.substring(1);
        }
        cleaned = stripRadixPrefix(cleaned, sourceRadix);
        if (cleaned.isEmpty()) {
            throw new ConversionException(ErrorCode.INVALID_NUMBER);
        }
        BigInteger value;
        try {
            value = new BigInteger(cleaned, sourceRadix);
        } catch (NumberFormatException e) {
            throw new ConversionException(ErrorCode.INVALID_NUMBER);
        }
        if (negative && value.signum() != 0) {
            value = value.negate();
        }
        return new NumberResult(
                value.toString(2),
                value.toString(8),
                value.toString(10),
                value.toString(16).toUpperCase(Locale.ROOT),
                value.toString(customTargetRadix).toUpperCase(Locale.ROOT),
                customTargetRadix,
                buildNumberAsciiPreview(value)
        );
    }

    /** 将指定格式的输入解码为字节序列，并同步格式化为 ASCII、UTF-8 与多进制字节表示。 */
    @NonNull
    public static TextResult convertText(@NonNull String rawInput,
                                         @NonNull TextFormat sourceFormat) throws ConversionException {
        byte[] bytes = switch (sourceFormat) {
            case HEX -> parseHexBytes(rawInput);
            case UTF8_STRING -> rawInput.getBytes(StandardCharsets.UTF_8);
            case ASCII -> parseAsciiBytes(rawInput);
            case BINARY_BYTES -> parseBinaryBytes(rawInput);
            case DECIMAL_BYTES -> parseDecimalBytes(rawInput);
            case OCTAL_BYTES -> parseOctalBytes(rawInput);
        };
        return formatBytes(bytes);
    }

    /** 解析十六进制文本，支持空格/逗号/冒号/短横线分隔以及 0x、\x 前缀。 */
    @NonNull
    static byte[] parseHexBytes(@NonNull String rawInput) throws ConversionException {
        String normalized = ESCAPED_HEX.matcher(rawInput).replaceAll(" ").trim();
        if (normalized.isEmpty()) {
            return new byte[0];
        }
        String[] tokens = DELIMITER.split(normalized);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (String rawToken : tokens) {
            if (rawToken.isEmpty()) {
                continue;
            }
            String token = rawToken;
            if (token.length() >= 2 && token.charAt(0) == '0'
                    && (token.charAt(1) == 'x' || token.charAt(1) == 'X')) {
                token = token.substring(2);
            }
            if (token.isEmpty()) {
                throw new ConversionException(ErrorCode.INVALID_HEX);
            }
            for (int i = 0; i < token.length(); i++) {
                if (Character.digit(token.charAt(i), 16) < 0) {
                    throw new ConversionException(ErrorCode.INVALID_HEX);
                }
            }
            if (token.length() == 1) {
                out.write(Character.digit(token.charAt(0), 16));
            } else if ((token.length() & 1) != 0) {
                throw new ConversionException(ErrorCode.ODD_HEX_LENGTH);
            } else {
                for (int i = 0; i < token.length(); i += 2) {
                    int hi = Character.digit(token.charAt(i), 16);
                    int lo = Character.digit(token.charAt(i + 1), 16);
                    out.write((hi << 4) | lo);
                }
            }
        }
        return out.toByteArray();
    }

    /** 按严格 7 位 ASCII 编码字符串，发现超范围字符时提示切换至 UTF-8 模式。 */
    @NonNull
    private static byte[] parseAsciiBytes(@NonNull String rawInput) throws ConversionException {
        byte[] bytes = new byte[rawInput.length()];
        for (int i = 0; i < rawInput.length(); i++) {
            char ch = rawInput.charAt(i);
            if (ch > 0x7F) {
                throw new ConversionException(ErrorCode.NON_ASCII_INPUT);
            }
            bytes[i] = (byte) ch;
        }
        return bytes;
    }

    /** 解析二进制字节序列，支持按分隔符逐字节输入或连续 8 位分组输入。 */
    @NonNull
    private static byte[] parseBinaryBytes(@NonNull String rawInput) throws ConversionException {
        String trimmed = rawInput.trim();
        if (trimmed.isEmpty()) {
            return new byte[0];
        }
        String[] tokens = DELIMITER.split(trimmed);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (String rawToken : tokens) {
            if (rawToken.isEmpty()) {
                continue;
            }
            String token = rawToken.replace("_", "");
            if (token.length() >= 2 && token.charAt(0) == '0'
                    && (token.charAt(1) == 'b' || token.charAt(1) == 'B')) {
                token = token.substring(2);
            }
            if (token.isEmpty()) {
                throw new ConversionException(ErrorCode.INVALID_BINARY_BYTES);
            }
            for (int i = 0; i < token.length(); i++) {
                char c = token.charAt(i);
                if (c != '0' && c != '1') {
                    throw new ConversionException(ErrorCode.INVALID_BINARY_BYTES);
                }
            }
            if (token.length() <= 8) {
                out.write(Integer.parseInt(token, 2));
            } else if (token.length() % 8 == 0) {
                for (int i = 0; i < token.length(); i += 8) {
                    out.write(Integer.parseInt(token.substring(i, i + 8), 2));
                }
            } else {
                throw new ConversionException(ErrorCode.INVALID_BINARY_BYTES);
            }
        }
        return out.toByteArray();
    }

    /** 解析 0–255 无符号十进制字节列表。 */
    @NonNull
    private static byte[] parseDecimalBytes(@NonNull String rawInput) throws ConversionException {
        String trimmed = rawInput.trim();
        if (trimmed.isEmpty()) {
            return new byte[0];
        }
        String[] tokens = DELIMITER.split(trimmed);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (String token : tokens) {
            if (token.isEmpty()) {
                continue;
            }
            int value = parseUnsignedByte(token, 10, ErrorCode.INVALID_DECIMAL_BYTES);
            out.write(value);
        }
        return out.toByteArray();
    }

    /** 解析 0–255 无符号八进制字节列表，支持可选 0o 前缀。 */
    @NonNull
    private static byte[] parseOctalBytes(@NonNull String rawInput) throws ConversionException {
        String trimmed = rawInput.trim();
        if (trimmed.isEmpty()) {
            return new byte[0];
        }
        String[] tokens = DELIMITER.split(trimmed);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (String rawToken : tokens) {
            if (rawToken.isEmpty()) {
                continue;
            }
            String token = rawToken;
            if (token.length() >= 2 && token.charAt(0) == '0'
                    && (token.charAt(1) == 'o' || token.charAt(1) == 'O')) {
                token = token.substring(2);
            }
            int value = parseUnsignedByte(token, 8, ErrorCode.INVALID_OCTAL_BYTES);
            out.write(value);
        }
        return out.toByteArray();
    }

    private static int parseUnsignedByte(@NonNull String token, int radix,
                                         @NonNull ErrorCode errorCode) throws ConversionException {
        if (token.isEmpty() || token.charAt(0) == '+' || token.charAt(0) == '-') {
            throw new ConversionException(errorCode);
        }
        try {
            int value = Integer.parseInt(token, radix);
            if (value < 0 || value > 255) {
                throw new ConversionException(errorCode);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ConversionException(errorCode);
        }
    }

    /** 将字节数组同步渲染为 ASCII、UTF-8、十六进制、二进制、十进制及八进制文本。 */
    @NonNull
    private static TextResult formatBytes(@NonNull byte[] bytes) {
        StringBuilder ascii = new StringBuilder(bytes.length);
        StringBuilder hexSpaced = new StringBuilder(bytes.length * 3);
        StringBuilder hexCompact = new StringBuilder(bytes.length * 2);
        StringBuilder binary = new StringBuilder(bytes.length * 9);
        StringBuilder decimal = new StringBuilder(bytes.length * 4);
        StringBuilder octal = new StringBuilder(bytes.length * 4);
        boolean pureAscii = true;

        for (int i = 0; i < bytes.length; i++) {
            int unsigned = bytes[i] & 0xFF;
            if (unsigned > 0x7F) {
                pureAscii = false;
            }
            if ((unsigned >= 0x20 && unsigned <= 0x7E)
                    || unsigned == '\n' || unsigned == '\r' || unsigned == '\t') {
                ascii.append((char) unsigned);
            } else {
                ascii.append('.');
            }

            if (i > 0) {
                hexSpaced.append(' ');
                binary.append(' ');
                decimal.append(' ');
                octal.append(' ');
            }
            String hexPair = String.format(Locale.ROOT, "%02X", unsigned);
            hexSpaced.append(hexPair);
            hexCompact.append(hexPair);
            String bin = Integer.toBinaryString(unsigned);
            for (int pad = bin.length(); pad < 8; pad++) {
                binary.append('0');
            }
            binary.append(bin);
            decimal.append(unsigned);
            octal.append(String.format(Locale.ROOT, "%03o", unsigned));
        }

        boolean validUtf8 = true;
        String utf8;
        try {
            utf8 = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            validUtf8 = false;
            utf8 = new String(bytes, StandardCharsets.UTF_8);
        }

        return new TextResult(
                bytes,
                ascii.toString(),
                pureAscii,
                utf8,
                validUtf8,
                hexSpaced.toString(),
                hexCompact.toString(),
                binary.toString(),
                decimal.toString(),
                octal.toString()
        );
    }

    /** 清理数值输入中的空白与下划线分隔符。 */
    @NonNull
    private static String stripNumberSeparators(@NonNull String rawInput) {
        StringBuilder out = new StringBuilder(rawInput.length());
        for (int i = 0; i < rawInput.length(); i++) {
            char c = rawInput.charAt(i);
            if (!Character.isWhitespace(c) && c != '_') {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** 仅在进制与常见前缀匹配时去除 0x / 0b / 0o 前缀。 */
    @NonNull
    private static String stripRadixPrefix(@NonNull String digits, int radix) {
        if (digits.length() < 2 || digits.charAt(0) != '0') {
            return digits;
        }
        char prefix = Character.toLowerCase(digits.charAt(1));
        if ((radix == 16 && prefix == 'x')
                || (radix == 2 && prefix == 'b')
                || (radix == 8 && prefix == 'o')) {
            return digits.substring(2);
        }
        return digits;
    }

    /** 对正整数的大端字节生成可打印 ASCII 预览，便于观察如 0x41 -> A、0x48656C6C6F -> Hello。 */
    @NonNull
    private static String buildNumberAsciiPreview(@NonNull BigInteger value) {
        if (value.signum() <= 0) {
            return "";
        }
        byte[] raw = value.toByteArray();
        int offset = (raw.length > 1 && raw[0] == 0) ? 1 : 0;
        int length = raw.length - offset;
        if (length <= 0 || length > MAX_ASCII_PREVIEW_BYTES) {
            return "";
        }
        StringBuilder sb = new StringBuilder(length);
        for (int i = offset; i < raw.length; i++) {
            int unsigned = raw[i] & 0xFF;
            if ((unsigned >= 0x20 && unsigned <= 0x7E)
                    || unsigned == '\t' || unsigned == '\n' || unsigned == '\r') {
                sb.append((char) unsigned);
            } else {
                return "";
            }
        }
        return sb.toString();
    }
}
