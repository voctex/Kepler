package com.voctex.feature.examples.nfc;

import android.content.Context;
import android.net.Uri;
import android.nfc.FormatException;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.Tag;
import android.nfc.TagLostException;
import android.nfc.tech.Ndef;
import android.nfc.tech.NdefFormatable;

import com.voctex.R;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.StringJoiner;

/** 标准 NDEF 消息编解码及标签读写，所有标签连接仅在工作线程内使用。 */
final class NfcTags {
    /** 只有成功读写的消息才交给历史记录，错误提示与读回不一致的内容均不保存。 */
    record Result(int status, String info, String content, NdefMessage message) {
        /** 创建仅供界面显示的结果，不附加待保存的消息。 */
        Result(int status, String info, String content) {
            this(status, info, content, null);
        }
    }

    /** 将非空原文或 HTTP(S) 网址编码为单条记录；无效输入返回 null。 */
    static NdefMessage encode(String input, boolean url) {
        String value = input.trim();
        if (value.isEmpty()) return null;
        if (!url) {
            return new NdefMessage(NdefRecord.createTextRecord(Locale.getDefault().getLanguage(), input));
        }
        Uri uri = Uri.parse(value).normalizeScheme();
        if (!("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))
                || uri.getHost() == null || uri.getHost().isEmpty()
                || value.chars().anyMatch(Character::isWhitespace)) return null;
        return new NdefMessage(NdefRecord.createUri(uri));
    }

    /** 按记录顺序返回可选中的文本，未知记录只显示类型和长度，网址不会被打开。 */
    static String decode(Context context, NdefMessage message) {
        if (message == null) return context.getString(R.string.nfc_empty);
        StringJoiner lines = new StringJoiner("\n\n");
        for (NdefRecord record : message.getRecords()) {
            byte[] payload = record.getPayload();
            if (record.getTnf() == NdefRecord.TNF_WELL_KNOWN
                    && Arrays.equals(record.getType(), NdefRecord.RTD_TEXT)) {
                int offset = payload.length == 0 ? 1 : 1 + (payload[0] & 0x3f);
                if (offset > payload.length) {
                    lines.add(context.getString(R.string.nfc_invalid_record));
                } else {
                    var charset = (payload[0] & 0x80) == 0 ? StandardCharsets.UTF_8 : StandardCharsets.UTF_16;
                    lines.add(new String(payload, offset, payload.length - offset, charset));
                }
            } else if (record.getTnf() == NdefRecord.TNF_MIME_MEDIA
                    && "text/plain".equals(record.toMimeType())) {
                lines.add(new String(payload, StandardCharsets.UTF_8));
            } else {
                Uri uri = record.toUri();
                String type = record.toMimeType();
                lines.add(uri != null ? uri.toString() : context.getString(R.string.nfc_other_record,
                        type == null ? "NDEF" : type, payload.length));
            }
        }
        return lines.length() == 0 ? context.getString(R.string.nfc_empty) : lines.toString();
    }

    /** 在后台读取标签；仅当传入已确认的消息时覆盖或格式化标签，返回可展示的结果。 */
    static Result transfer(Context context, Tag tag, NdefMessage write) {
        String info = describe(tag);
        try (Ndef ndef = Ndef.get(tag)) {
            if (ndef == null) {
                try (NdefFormatable blank = NdefFormatable.get(tag)) {
                    if (blank == null) return new Result(R.string.nfc_incompatible, info, "");
                    if (write == null) return new Result(R.string.nfc_unformatted, info, "");
                    blank.connect();
                    blank.format(write);
                    return new Result(R.string.nfc_formatted, info, decode(context, write), write);
                }
            }
            int capacity = ndef.getMaxSize();
            info += "\n" + context.getString(ndef.isWritable() ? R.string.nfc_writable
                    : R.string.nfc_locked, capacity);
            if (write != null) {
                if (!ndef.isWritable()) return new Result(R.string.nfc_read_only, info, "");
                if (write.getByteArrayLength() > capacity) {
                    return new Result(R.string.nfc_too_large, info, "");
                }
            }
            ndef.connect();
            if (write != null) ndef.writeNdefMessage(write);
            NdefMessage actual = ndef.getNdefMessage();
            if (write != null && !write.equals(actual)) {
                return new Result(R.string.nfc_verify_failed, info, decode(context, actual));
            }
            return new Result(write == null ? R.string.nfc_read_ok : R.string.nfc_written,
                    info, decode(context, actual), actual);
        } catch (TagLostException e) {
            return new Result(R.string.nfc_lost, info, "");
        } catch (IOException | FormatException | SecurityException | IllegalStateException e) {
            return new Result(write == null ? R.string.nfc_read_error : R.string.nfc_write_error, info, "");
        }
    }

    /** 返回标签标识和技术列表，便于识别不支持 NDEF 的标签。 */
    private static String describe(Tag tag) {
        StringJoiner tech = new StringJoiner(" · ");
        for (String name : tag.getTechList()) tech.add(name.substring(name.lastIndexOf('.') + 1));
        StringJoiner id = new StringJoiner(":");
        if (tag.getId() != null) {
            for (byte b : tag.getId()) id.add(String.format(Locale.ROOT, "%02X", b));
        }
        return id.length() == 0 ? tech.toString() : "ID  " + id + "\n" + tech;
    }
}
