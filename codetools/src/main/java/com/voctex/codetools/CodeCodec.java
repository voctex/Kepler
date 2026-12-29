package com.voctex.codetools;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.NotFoundException;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;

import java.util.EnumMap;
import java.util.EnumSet;

/** 生成带留白的码图，统一相机和图库的离线解码规则。 */
final class CodeCodec {
    private static final int SMALL_QR_SIDE = 320;
    private static final int DETAIL_SIDE = 720;
    private final BarcodeLineReader barcodes = new BarcodeLineReader();
    private final MultiFormatReader reader = new MultiFormatReader();
    private final MultiFormatReader qrReader = new MultiFormatReader();
    private final MultiFormatReader detailReader = new MultiFormatReader();
    private int frameNumber;
    private byte[] scratch;

    /** 分别复用常规二维码、精细二维码和支持多格式反色重试的完整读码器。 */
    CodeCodec() {
        var hints = new EnumMap<DecodeHintType, Object>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, true);
        hints.put(DecodeHintType.ALSO_INVERTED, true);
        reader.setHints(hints);
        var qrHints = new EnumMap<DecodeHintType, Object>(DecodeHintType.class);
        qrHints.put(DecodeHintType.POSSIBLE_FORMATS, EnumSet.of(BarcodeFormat.QR_CODE));
        qrReader.setHints(qrHints);
        var detailHints = new EnumMap<>(qrHints);
        detailHints.put(DecodeHintType.TRY_HARDER, true);
        detailReader.setHints(detailHints);
    }

    /** 按原文编码，条形码限制长度和字符集以保证清晰度，二维码超容量时抛出 WriterException。 */
    static BitMatrix encode(String text, boolean barcode) throws WriterException {
        if (text.trim().isEmpty()) throw new IllegalArgumentException("Empty content");
        var hints = new EnumMap<EncodeHintType, Object>(EncodeHintType.class);
        if (barcode) {
            if (!text.matches("[ -~]{1,48}")) throw new IllegalArgumentException("Invalid Code 128 content");
            hints.put(EncodeHintType.MARGIN, 24);
            return new MultiFormatWriter().encode(text, BarcodeFormat.CODE_128, 1536, 448, hints);
        }
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        return new MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, 1024, 1024, hints);
    }

    /** 每帧先用原始精度读中心条码。按四帧循环分摊扩展扫描、精细二维码和全视野搜索。 */
    Result decodeFrame(LuminanceSource source, int rotation) {
        int phase = frameNumber;
        frameNumber = (frameNumber + 1) % 4;
        Result barcode = barcodes.decode(source, phase == 1);
        if (barcode != null) return barcode;
        int shorter = Math.min(source.getWidth(), source.getHeight());
        int scale = shorter >= 900 ? 2 : 1;
        if (phase == 3) {
            return search(sample(source, source.getWidth(), source.getHeight(), scale, rotation), reader);
        }
        // QR 码可直接按传感器方向读取。定期保留中央原像素，兼顾远处的小码。
        if (phase == 1 || phase == 2) {
            int side = Math.min(phase == 1 ? SMALL_QR_SIDE : DETAIL_SIDE, shorter);
            return search(sample(source, side, side, 1, 0), detailReader);
        }
        return search(sample(source, shorter, shorter, scale, 0), qrReader);
    }

    /** 取中心区域，按原尺寸或二分之一采样。只对备用搜索的亮度图转向，复用缓冲区。 */
    private LuminanceSource sample(LuminanceSource source, int cropWidth, int cropHeight, int scale, int rotation) {
        int stride = source.getWidth();
        int width = cropWidth / scale;
        int height = cropHeight / scale;
        int left = (stride - width * scale) / 2;
        int top = (source.getHeight() - height * scale) / 2;
        if (width == stride && height == source.getHeight() && rotation == 0) return source;
        boolean transpose = rotation == 90 || rotation == 270;
        int increment = transpose ? height : 1;
        if (rotation == 180 || rotation == 270) increment = -increment;
        if (scratch == null || scratch.length < width * height) scratch = new byte[width * height];
        byte[] pixels = source.getMatrix();
        for (int y = 0; y < height; y++) {
            int index = (top + y * scale) * stride + left;
            if (scale == 1 && rotation == 0) {
                System.arraycopy(pixels, index, scratch, y * width, width);
                continue;
            }
            int output = switch (rotation) {
                case 90 -> height - 1 - y;
                case 180 -> (height - y) * width - 1;
                case 270 -> (width - 1) * height + y;
                default -> y * width;
            };
            for (int x = 0; x < width; x++, index += scale) {
                scratch[output] = scale == 1 ? pixels[index] : (byte) (((pixels[index] & 255)
                        + (pixels[index + 1] & 255) + (pixels[index + stride] & 255)
                        + (pixels[index + stride + 1] & 255)) / 4);
                output += increment;
            }
        }
        int w = transpose ? height : width;
        int h = transpose ? width : height;
        return new PlanarYUVLuminanceSource(scratch, w, h, 0, 0, w, h, false);
    }

    /** 单张图片不降采样，扫描全部方向和位置并保留完整格式识别。 */
    Result decode(LuminanceSource source) {
        Result barcode = barcodes.decode(source, true);
        return barcode != null ? barcode : search(source, reader);
    }

    /** 用指定的 ZXing 读码器识别亮度图，未命中时重置状态供下帧复用。 */
    private Result search(LuminanceSource source, MultiFormatReader fallback) {
        try {
            return fallback.decodeWithState(new BinaryBitmap(new HybridBinarizer(source)));
        } catch (NotFoundException ignored) {
            return null;
        } finally {
            fallback.reset();
        }
    }
}
