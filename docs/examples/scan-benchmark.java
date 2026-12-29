package com.voctex.codetools;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.WriterException;

import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

/**
 * 在桌面 JVM 复测扫码模块的单帧解码开销。运行说明见 docs/scan-optimization.md。
 * @author Voctex.Chen
 */
final class ScanBenchmark {
    private static final int WIDTH = 1080;
    private static final int HEIGHT = 1920;
    private static final String PAYLOAD = "KPL-0042";

    /** 依次测试五种固定画面，输出命中数、意外结果数及毫秒耗时。 */
    public static void main(String[] args) throws WriterException {
        for (String name : new String[]{"empty", "texture", "qr", "bar", "vertical"}) {
            var source = frame(name);
            var codec = new CodeCodec();
            for (int i = 0; i < 32; i++) codec.decodeFrame(source, 0);

            long[] times = new long[96];
            int hits = 0;
            int unexpected = 0;
            boolean hasCode = !name.equals("empty") && !name.equals("texture");
            var expected = name.equals("qr") ? BarcodeFormat.QR_CODE : BarcodeFormat.CODE_128;
            for (int i = 0; i < times.length; i++) {
                long start = System.nanoTime();
                var result = codec.decodeFrame(source, 0);
                times[i] = System.nanoTime() - start;
                if (result == null) continue;
                if (hasCode && expected == result.getBarcodeFormat() && PAYLOAD.equals(result.getText())) {
                    hits++;
                } else {
                    unexpected++;
                }
            }
            Arrays.sort(times);
            System.out.printf(Locale.ROOT,
                    "%s hits=%d/96 unexpected=%d mean=%.3f p50=%.3f p95=%.3f ms%n",
                    name, hits, unexpected, Arrays.stream(times).average().orElseThrow() / 1e6,
                    times[48] / 1e6, times[91] / 1e6);
        }
    }

    /** 按场景名构造可重复的亮度图，纹理噪声使用固定种子，制图耗时不计入解码。 */
    private static PlanarYUVLuminanceSource frame(String name) throws WriterException {
        byte[] pixels = new byte[WIDTH * HEIGHT];
        Arrays.fill(pixels, (byte) 222);
        if (name.equals("texture")) {
            var random = new Random(22);
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    pixels[y * WIDTH + x] = (byte) (100 + 36 * Math.sin(x * .046)
                            * Math.cos(y * .025) + random.nextInt(34));
                }
            }
        } else if (!name.equals("empty")) {
            boolean qr = name.equals("qr");
            var matrix = new MultiFormatWriter().encode(PAYLOAD,
                    qr ? BarcodeFormat.QR_CODE : BarcodeFormat.CODE_128, qr ? 384 : 600, qr ? 384 : 124);
            boolean vertical = name.equals("vertical");
            for (int i = 0; i < matrix.getWidth(); i++) {
                for (int j = 0; j < matrix.getHeight(); j++) {
                    int dx = i - matrix.getWidth() / 2;
                    int dy = j - matrix.getHeight() / 2;
                    int x = WIDTH / 2 + (vertical ? -dy : dx);
                    int y = HEIGHT / 2 + (vertical ? dx : dy);
                    pixels[y * WIDTH + x] = (byte) (matrix.get(i, j) ? 24 : 227);
                }
            }
        }
        return new PlanarYUVLuminanceSource(pixels, WIDTH, HEIGHT, 0, 0, WIDTH, HEIGHT, false);
    }
}
