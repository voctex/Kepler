package com.voctex.codetools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.WriterException;

import org.junit.Test;

import java.nio.ByteBuffer;

/** 使用带行填充的模拟相机帧检验实际编码和解码路径。 */
public class CodeCodecTest {
    /** 二维码中的中文、换行、表情及首尾空格必须逐字保留。 */
    @Test public void qrPreservesUtf8() throws Exception {
        roundTrip("  克卜勒 🪐\nhttps://example.org/123  ", BarcodeFormat.QR_CODE);
    }

    /** 条形码支持英文、数字和半角符号，保留数字前导零。 */
    @Test public void code128PreservesIdentifiers() throws Exception {
        roundTrip("001234-KEPLER/42", BarcodeFormat.CODE_128);
        roundTrip("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuv", BarcodeFormat.CODE_128);
    }

    /** 拒绝空白、超长内容、控制符和不支持的条形码字符。 */
    @Test public void invalidInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CodeCodec.encode(" \n", false));
        assertThrows(IllegalArgumentException.class, () -> CodeCodec.encode("中文", true));
        assertThrows(IllegalArgumentException.class, () -> CodeCodec.encode("AB\n12", true));
        assertThrows(IllegalArgumentException.class, () -> CodeCodec.encode("a".repeat(49), true));
        assertThrows(WriterException.class, () -> CodeCodec.encode("星".repeat(2000), false));
    }

    /** 验证带行填充和紧密排列的亮度数据，确认实时和单图路径均保留原文。 */
    private void roundTrip(String content, BarcodeFormat format) throws Exception {
        var matrix = CodeCodec.encode(content, format == BarcodeFormat.CODE_128);
        int width = matrix.getWidth();
        int height = matrix.getHeight();
        int stride = width + 12;
        var padded = ByteBuffer.allocate(3 + stride * (height - 1) + width);
        for (int y = 0; y < height; y++) {
            padded.position(3 + y * stride);
            for (int x = 0; x < width; x++) padded.put((byte) (matrix.get(x, y) ? 0 : 255));
        }
        padded.position(3);
        byte[] pixels = new byte[width * height];
        ScanActivity.copyLuminance(padded, stride, width, height, pixels);
        var reader = new CodeCodec();
        var source = new PlanarYUVLuminanceSource(pixels, width, height, 0, 0, width, height, false);
        var compact = new byte[pixels.length];
        ScanActivity.copyLuminance(ByteBuffer.wrap(pixels), width, width, height, compact);
        org.junit.Assert.assertArrayEquals(pixels, compact);
        var realtime = reader.decodeFrame(source, 0);
        assertNotNull(realtime);
        assertEquals(format, realtime.getBarcodeFormat());
        assertEquals(content, realtime.getText());
        var result = reader.decode(source);
        assertNotNull(result);
        assertEquals(format, result.getBarcodeFormat());
        assertEquals(content, result.getText());
    }
}
