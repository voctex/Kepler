package com.voctex.codetools;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.common.BitArray;
import com.google.zxing.oned.MultiFormatOneDReader;

import java.util.EnumMap;
import java.util.EnumSet;

/** 在亮度平面直接采样不同方向的扫描线，避免为每个角度旋转整张图。单线程复用。 */
final class BarcodeLineReader {
    private static final int[] ANGLES = {0, 90, 15, -15, 30, -30, 45, -45, 60, -60, 75, -75};
    private static final int[] OFFSETS = {0, 1, -1};
    private static final int SAMPLES_PER_PIXEL = 2;
    private static final int BLOCK = 16 * SAMPLES_PER_PIXEL;
    private final MultiFormatOneDReader reader;
    private int[] samples;
    private BitArray bits;

    /** 优先识别常用零售码和物流码，其他制式继续交由整帧读码器处理。 */
    BarcodeLineReader() {
        var hints = new EnumMap<DecodeHintType, Object>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, EnumSet.of(BarcodeFormat.EAN_13, BarcodeFormat.EAN_8,
                BarcodeFormat.UPC_A, BarcodeFormat.UPC_E, BarcodeFormat.CODE_128, BarcodeFormat.CODE_39,
                BarcodeFormat.CODE_93, BarcodeFormat.ITF, BarcodeFormat.CODABAR));
        reader = new MultiFormatOneDReader(hints);
    }

    /** 优先读中心，指定扩展搜索时再扫两侧。相邻平行线的制式和内容均一致才返回。 */
    Result decode(LuminanceSource source, boolean expanded) {
        int width = source.getWidth();
        int height = source.getHeight();
        if (Math.max(width, height) < 64) return null;
        byte[] pixels = source.getMatrix();
        int length = (int) Math.ceil(Math.hypot(width, height)) * SAMPLES_PER_PIXEL;
        if (samples == null || samples.length != length) {
            samples = new int[length];
            bits = new BitArray(length);
        }
        int step = Math.max(4, Math.min(width, height) / 12);
        for (int angle : ANGLES) {
            double dx = Math.cos(Math.toRadians(angle));
            double dy = Math.sin(Math.toRadians(angle));
            for (int offset : OFFSETS) {
                if (!expanded && offset != 0) break;
                int distance = offset * step;
                Result first = readLine(pixels, width, height, dx, dy, distance);
                if (first == null) continue;
                Result second = readLine(pixels, width, height, dx, dy, distance + 3);
                if (second != null && first.getBarcodeFormat() == second.getBarcodeFormat()
                        && first.getText().equals(second.getText())) return first;
            }
        }
        return null;
    }

    /** 每隔半个像素双线性插值，减小斜向窄条取整误差，再从两端尝试识别。 */
    private Result readLine(byte[] pixels, int width, int height, double dx, double dy, int offset) {
        double stepX = dx / SAMPLES_PER_PIXEL;
        double stepY = dy / SAMPLES_PER_PIXEL;
        double x = width / 2 - stepX * (samples.length / 2) - dy * offset;
        double y = height / 2 - stepY * (samples.length / 2) + dx * offset;
        for (int i = 0; i < samples.length; i++, x += stepX, y += stepY) {
            if (x < 0 || y < 0 || x >= width - 1 || y >= height - 1) {
                samples[i] = 255;
                continue;
            }
            int index = (int) y * width + (int) x;
            double fx = x - (int) x;
            double fy = y - (int) y;
            double top = (pixels[index] & 255) * (1 - fx) + (pixels[index + 1] & 255) * fx;
            double bottom = (pixels[index + width] & 255) * (1 - fx) + (pixels[index + width + 1] & 255) * fx;
            samples[i] = (int) Math.round(top * (1 - fy) + bottom * fy);
        }
        if (!threshold()) return null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                return reader.decodeRow(0, bits, null);
            } catch (NotFoundException ignored) {
                if (attempt == 0) bits.reverse();
            } finally {
                reader.reset();
            }
        }
        return null;
    }

    /** 根据每段及左右相邻段的亮度范围确定阈值，跳过没有明显条纹的扫描线。 */
    private boolean threshold() {
        bits.clear();
        int transitions = 0;
        boolean previous = false;
        for (int start = 0; start < samples.length; start += BLOCK) {
            int low = 255;
            int high = 0;
            int end = Math.min(start + BLOCK, samples.length);
            int right = Math.min(end + BLOCK, samples.length);
            for (int i = Math.max(0, start - BLOCK); i < right; i++) {
                low = Math.min(low, samples[i]);
                high = Math.max(high, samples[i]);
            }
            int middle = (low + high) / 2;
            for (int i = start; i < end; i++) {
                boolean dark = high - low >= 16 && samples[i] < middle;
                if (dark) bits.set(i);
                if (dark != previous) transitions++;
                previous = dark;
            }
        }
        return transitions >= 20;
    }
}
