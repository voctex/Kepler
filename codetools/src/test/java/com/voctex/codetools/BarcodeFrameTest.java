package com.voctex.codetools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.common.BitMatrix;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

/** 用已知内容模拟条形码在相机取景框中的方向、像素密度、离焦和不均匀照明。 */
public class BarcodeFrameTest {
    private static final int WIDTH = 720;
    private static final int HEIGHT = 1080;

    /** 在默认方向的实时预览中逐帧校验商品码及物流码，统一报告漏读和误读。 */
    @Test public void recognizesTiltedAndShadedBarcodes() throws Exception {
        var failures = new ArrayList<String>();
        var reader = new CodeCodec();
        for (var format : new BarcodeFormat[]{BarcodeFormat.EAN_13, BarcodeFormat.CODE_128}) {
            String text = format == BarcodeFormat.EAN_13 ? "6901234567892" : "KPL-0042";
            var pattern = new MultiFormatWriter().encode(text, format, 0, 1);
            for (int angle : new int[]{0, 23, -44, 71, 90}) {
                for (int mode = 0; mode < 3; mode++) {
                    var result = reader.decodeFrame(frame(pattern, angle, mode), 0);
                    if (result == null || result.getBarcodeFormat() != format || !text.equals(result.getText())) {
                        failures.add(format + "/" + angle + "/" + mode + "=" + result);
                    }
                }
            }
        }
        assertTrue(failures.size() + " of 30 failed: " + failures, failures.isEmpty());
    }

    /** 取景框外侧的条形码仍应在一次搜索周期内读出，覆盖横屏、竖屏和反向握持。 */
    @Test public void fullViewFindsOffsetBarcodeAtEveryRotation() throws Exception {
        var pattern = new MultiFormatWriter().encode("KPL-0042", BarcodeFormat.CODE_128, 640, 112);
        for (int rotation : new int[]{0, 90, 180, 270}) {
            boolean portrait = rotation == 90 || rotation == 270;
            var input = sensorFrame(pattern, portrait, 320);
            var reader = new CodeCodec();
            for (int i = 0; i < 3; i++) assertNull(reader.decodeFrame(input, rotation));
            var result = reader.decodeFrame(input, rotation);
            assertNotNull("rotation " + rotation, result);
            assertEquals("KPL-0042", result.getText());
            assertEquals(BarcodeFormat.CODE_128, result.getBarcodeFormat());
        }
    }

    /** 中心线以外的窄条码需要扩展扫描，不能依赖缩小后的全图。 */
    @Test public void expandedLinesKeepOriginalResolution() throws Exception {
        var pattern = new MultiFormatWriter().encode("KPL-0042", BarcodeFormat.CODE_128, 276, 32);
        var input = sensorFrame(pattern, true, 90);
        var reader = new CodeCodec();
        assertNull(reader.decodeFrame(input, 90));
        var result = reader.decodeFrame(input, 90);
        assertNotNull(result);
        assertEquals("KPL-0042", result.getText());
    }

    /** 大小两种二维码都应在前三帧识别，验证原分辨率补扫和旋转画面。 */
    @Test public void readsSmallAndLargeQrFromSensor() throws Exception {
        for (int side : new int[]{39, 900}) {
            var matrix = new MultiFormatWriter().encode("Kepler", BarcodeFormat.QR_CODE, side, side);
            var input = sensorFrame(matrix, true, 0);
            var reader = new CodeCodec();
            var result = reader.decodeFrame(input, 270);
            for (int i = 1; result == null && i < 3; i++) result = reader.decodeFrame(input, 270);
            assertNotNull("side " + side, result);
            assertEquals("Kepler", result.getText());
        }
    }

    /** 构造 1080p 原始传感器帧，按手机方向将码图放在距中心指定像素的位置。 */
    private static PlanarYUVLuminanceSource sensorFrame(BitMatrix matrix, boolean portrait, int offset) {
        int width = 1920;
        int height = 1080;
        byte[] data = new byte[width * height];
        Arrays.fill(data, (byte) 235);
        for (int y = 0; y < matrix.getHeight(); y++) {
            for (int x = 0; x < matrix.getWidth(); x++) {
                int dx = x - matrix.getWidth() / 2;
                int dy = y - matrix.getHeight() / 2 + offset;
                int px = width / 2 + (portrait ? -dy : dx);
                int py = height / 2 + (portrait ? dx : dy);
                if (matrix.get(x, y)) data[py * width + px] = 20;
            }
        }
        return new PlanarYUVLuminanceSource(data, width, height, 0, 0, width, height, false);
    }

    /** 不同传感器方向的实时路径和单图搜索都应拒绝噪声和规则条纹。 */
    @Test public void rejectsNoiseAndStripes() {
        var reader = new CodeCodec();
        byte[] pixels = new byte[WIDTH * HEIGHT];
        new Random(42).nextBytes(pixels);
        assertNull(reader.decodeFrame(source(pixels), 90));
        assertNull(reader.decode(source(pixels)));
        for (int i = 0; i < pixels.length; i++) pixels[i] = (byte) ((i % 8 < 4) ? 30 : 220);
        assertNull(reader.decodeFrame(source(pixels), 270));
        assertNull(reader.decode(source(pixels)));
    }

    /** 将单行条码投影到倾斜平面，分别模拟正常、较远和轻微模糊伴随阴影的情况。 */
    private static PlanarYUVLuminanceSource frame(BitMatrix pattern, int angle, int mode) {
        double cos = Math.cos(Math.toRadians(angle));
        double sin = Math.sin(Math.toRadians(angle));
        int unit = mode == 1 ? 2 : 4;
        byte[] pixels = new byte[WIDTH * HEIGHT];
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                double dx = x - WIDTH / 2.0;
                double dy = y - HEIGHT / 2.0;
                double offset = dx * cos + dy * sin;
                double cross = dy * cos - dx * sin;
                int light = mode == 2 ? 165 + (int) (offset / 5) : 235;
                int dark = mode == 2 ? light - 60 : 25;
                int value = light;
                if (Math.abs(cross) < 12 * unit) {
                    int sum = 0;
                    int blur = mode == 2 ? 1 : 0;
                    for (int d = -blur; d <= blur; d++) {
                        int bit = (int) Math.floor((offset + d) / unit + pattern.getWidth() / 2.0);
                        sum += bit >= 0 && bit < pattern.getWidth() && pattern.get(bit, 0) ? dark : light;
                    }
                    value = sum / (2 * blur + 1);
                }
                pixels[y * WIDTH + x] = (byte) Math.min(255, value);
            }
        }
        return source(pixels);
    }

    /** 构造与实时分析器相同的连续 Y 平面。 */
    private static PlanarYUVLuminanceSource source(byte[] pixels) {
        return new PlanarYUVLuminanceSource(pixels, WIDTH, HEIGHT, 0, 0, WIDTH, HEIGHT, false);
    }
}
