package com.voctex.feature.radix;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.ClipboardManager;
import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.voctex.R;
import com.voctex.feature.radix.RadixConverter.ConversionException;
import com.voctex.feature.radix.RadixConverter.ErrorCode;
import com.voctex.feature.radix.RadixConverter.NumberResult;
import com.voctex.feature.radix.RadixConverter.TextFormat;
import com.voctex.feature.radix.RadixConverter.TextResult;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37}, qualifiers = "zh-rCN-night")
public class RadixConverterTest {

    /** 验证 16 进制转 ASCII、UTF-8 中文字符串以及各种常见分隔与前缀格式。 */
    @Test
    public void convertsHexToAsciiUtf8AndOtherByteBases() throws ConversionException {
        TextResult hello = RadixConverter.convertText("48 65 6C 6C 6F", TextFormat.HEX);
        assertEquals("Hello", hello.ascii);
        assertTrue(hello.pureAscii);
        assertEquals("Hello", hello.utf8);
        assertTrue(hello.validUtf8);
        assertEquals("48 65 6C 6C 6F", hello.hexSpaced);
        assertEquals("48656C6C6F", hello.hexCompact);
        assertEquals("01001000 01100101 01101100 01101100 01101111", hello.binaryBytes);
        assertEquals("72 101 108 108 111", hello.decimalBytes);
        assertEquals("110 145 154 154 157", hello.octalBytes);

        // 连续十六进制、0x 前缀、冒号和 \x 转义格式
        assertEquals("Hello", RadixConverter.convertText("48656c6c6f", TextFormat.HEX).ascii);
        assertEquals("Hi", RadixConverter.convertText("0x48, 0x69", TextFormat.HEX).ascii);
        assertEquals("AB", RadixConverter.convertText("\\x41\\x42", TextFormat.HEX).ascii);
        assertEquals("AB", RadixConverter.convertText("41:42", TextFormat.HEX).ascii);

        // UTF-8 中文解码与非 ASCII 标记
        TextResult chinese = RadixConverter.convertText("E4 BD A0 E5 A5 BD", TextFormat.HEX);
        assertEquals("你好", chinese.utf8);
        assertTrue(chinese.validUtf8);
        assertFalse(chinese.pureAscii);
        assertEquals("......", chinese.ascii);

        // 非法 UTF-8 字节序列提示
        TextResult invalidUtf8 = RadixConverter.convertText("FF FE", TextFormat.HEX);
        assertFalse(invalidUtf8.validUtf8);
        assertFalse(invalidUtf8.pureAscii);
    }

    /** 验证字符串及其他进制字节反推回十六进制和 ASCII。 */
    @Test
    public void convertsStringAndOtherByteFormats() throws ConversionException {
        TextResult fromUtf8 = RadixConverter.convertText("你好", TextFormat.UTF8_STRING);
        assertEquals("E4 BD A0 E5 A5 BD", fromUtf8.hexSpaced);
        assertEquals("E4BDA0E5A5BD", fromUtf8.hexCompact);

        TextResult fromBin = RadixConverter.convertText("01000001 01000010", TextFormat.BINARY_BYTES);
        assertEquals("AB", fromBin.ascii);
        assertEquals("41 42", fromBin.hexSpaced);

        TextResult fromDec = RadixConverter.convertText("65, 66, 67", TextFormat.DECIMAL_BYTES);
        assertEquals("ABC", fromDec.ascii);

        TextResult fromOct = RadixConverter.convertText("101 102", TextFormat.OCTAL_BYTES);
        assertEquals("AB", fromOct.ascii);

        ConversionException nonAscii = assertThrows(ConversionException.class,
                () -> RadixConverter.convertText("你好", TextFormat.ASCII));
        assertEquals(ErrorCode.NON_ASCII_INPUT, nonAscii.code);

        ConversionException oddHex = assertThrows(ConversionException.class,
                () -> RadixConverter.convertText("486", TextFormat.HEX));
        assertEquals(ErrorCode.ODD_HEX_LENGTH, oddHex.code);

        ConversionException badDec = assertThrows(ConversionException.class,
                () -> RadixConverter.convertText("256", TextFormat.DECIMAL_BYTES));
        assertEquals(ErrorCode.INVALID_DECIMAL_BYTES, badDec.code);
    }

    /** 验证大整数 2/8/10/16 及自定义进制互转、负数、前缀与 ASCII 预览。 */
    @Test
    public void convertsNumbersAcrossRadicesIncludingBigIntegers() throws ConversionException {
        NumberResult dec = RadixConverter.convertNumber("255", 10, 36);
        assertEquals("11111111", dec.binary);
        assertEquals("377", dec.octal);
        assertEquals("255", dec.decimal);
        assertEquals("FF", dec.hex);
        assertEquals("73", dec.custom);

        NumberResult hexHello = RadixConverter.convertNumber("0x48656C6C6F", 16, 32);
        assertEquals("310939249775", hexHello.decimal);
        assertEquals("Hello", hexHello.asciiPreview);

        NumberResult negative = RadixConverter.convertNumber("-0b1010_1010", 2, 16);
        assertEquals("-170", negative.decimal);
        assertEquals("-AA", negative.hex);
        assertEquals("", negative.asciiPreview);

        // 超出 long 范围的大整数
        NumberResult big = RadixConverter.convertNumber("FFFFFFFFFFFFFFFF1", 16, 10);
        assertEquals("295147905179352825841", big.decimal);
        assertEquals("FFFFFFFFFFFFFFFF1", big.hex);

        ConversionException badNum = assertThrows(ConversionException.class,
                () -> RadixConverter.convertNumber("102", 2, 10));
        assertEquals(ErrorCode.INVALID_NUMBER, badNum.code);
    }

    /** 验证界面默认 Hex 转 ASCII/UTF-8、格式切换、数值进制切换、复制、清空及页面重建恢复。 */
    @Test
    public void activityConvertsCopiesAndRestoresState() {
        try (var controller = Robolectric.buildActivity(RadixConverterActivity.class).setup()) {
            RadixConverterActivity activity = controller.get();
            EditText input = activity.findViewById(R.id.radix_input);
            TextView asciiValue = activity.findViewById(R.id.result_ascii).findViewById(R.id.result_value);
            TextView utf8Value = activity.findViewById(R.id.result_utf8).findViewById(R.id.result_value);
            TextView hexSpaced = activity.findViewById(R.id.result_hex_spaced).findViewById(R.id.result_value);

            // 默认示例：48 65 6C 6C 6F -> Hello
            assertEquals("48 65 6C 6C 6F", input.getText().toString());
            assertEquals("Hello", asciiValue.getText().toString());
            assertEquals("Hello", utf8Value.getText().toString());

            // 输入 UTF-8 中文十六进制
            input.setText("E4 BD A0 E5 A5 BD");
            assertEquals("你好", utf8Value.getText().toString());
            assertEquals("......", asciiValue.getText().toString());

            // 点击复制按钮
            activity.findViewById(R.id.result_utf8).findViewById(R.id.result_copy).performClick();
            ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            assertNotNull(clipboard.getPrimaryClip());
            assertEquals("你好", clipboard.getPrimaryClip().getItemAt(0).getText().toString());

            // 切换输入格式为 UTF-8 字符串
            activity.findViewById(R.id.radix_source_picker).performClick();
            AlertDialog formatDialog = (AlertDialog) ShadowDialog.getLatestDialog();
            var formatList = formatDialog.getListView();
            formatList.performItemClick(formatList.getChildAt(1), 1, 1);
            input.setText("Kepler");
            assertEquals("4B 65 70 6C 65 72", hexSpaced.getText().toString());

            // 切换到数值进制模式
            activity.findViewById(R.id.radix_mode_number).performClick();
            assertEquals(View.VISIBLE, activity.findViewById(R.id.radix_number_results).getVisibility());
            assertEquals(View.GONE, activity.findViewById(R.id.radix_text_results).getVisibility());
            TextView numHex = activity.findViewById(R.id.result_num_hex).findViewById(R.id.result_value);
            TextView numBin = activity.findViewById(R.id.result_num_bin).findViewById(R.id.result_value);
            assertEquals("FF", numHex.getText().toString());
            assertEquals("11111111", numBin.getText().toString());

            // 修改数值并重建 Activity 验证状态保持
            input.setText("4096");
            assertEquals("1000", numHex.getText().toString());
            controller.recreate();
            activity = controller.get();
            assertEquals(View.VISIBLE, activity.findViewById(R.id.radix_number_results).getVisibility());
            TextView restoredHex = activity.findViewById(R.id.result_num_hex).findViewById(R.id.result_value);
            assertEquals("1000", restoredHex.getText().toString());

            // 清空输入
            activity.findViewById(R.id.radix_clear).performClick();
            assertEquals("—", restoredHex.getText().toString());
        }
    }
}
