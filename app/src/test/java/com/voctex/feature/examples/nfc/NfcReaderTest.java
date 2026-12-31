package com.voctex.feature.examples.nfc;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.pm.PackageManager;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.TagLostException;
import android.nfc.tech.Ndef;
import android.nfc.tech.NdefFormatable;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.voctex.R;
import com.voctex.databinding.ActivityNfcBinding;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowBasicTagTechnology;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowNfcAdapter;

import java.util.concurrent.TimeUnit;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37}, qualifiers = "zh-rCN-night",
        shadows = {NfcReaderTest.TestNdef.class, NfcReaderTest.TestBlank.class})
public class NfcReaderTest {
    private Context app;
    private ShadowNfcAdapter reader;

    /** 为每个用例重置模拟读卡器和可写标签。 */
    @Before
    public void prepare() {
        app = RuntimeEnvironment.getApplication();
        shadowOf(app.getPackageManager()).setSystemFeature(PackageManager.FEATURE_NFC, true);
        ShadowNfcAdapter.setNfcHardwareExists(true);
        reader = shadowOf(NfcAdapter.getDefaultAdapter(app));
        reader.setEnabled(true);
        TestNdef.available = true;
        TestBlank.available = false;
        TestNdef.writable = true;
        TestNdef.lost = false;
        TestNdef.writes = 0;
        TestNdef.saved = null;
    }

    /** 仅当存在写入请求且标签允许格式化时才初始化空标签。 */
    @Test
    public void handlesBlankAndUnsupportedTags() {
        TestNdef.available = false;
        Tag tag = ShadowNfcAdapter.createMockTag();
        var message = NfcTags.encode("https://example.org", true);
        assertEquals(R.string.nfc_incompatible, NfcTags.transfer(app, tag, message).status());
        TestBlank.available = true;
        assertEquals(R.string.nfc_unformatted, NfcTags.transfer(app, tag, null).status());
        assertNull(TestNdef.saved);
        assertEquals(R.string.nfc_formatted, NfcTags.transfer(app, tag, message).status());
        assertEquals(message, TestNdef.saved);
    }

    /** 确认文本保留空白、网址以 URI 记录存储，且损坏的记录不影响其余内容。 */
    @Test
    public void decodesRecordsAndRejectsInvalidInput() throws Exception {
        String input = " 你好\nKepler 🚀 ";
        var text = NfcTags.encode(input, false);
        assertEquals(input, NfcTags.decode(app, new NdefMessage(text.toByteArray())));
        var url = NfcTags.encode("https://example.com/path", true);
        assertEquals("https://example.com/path", url.getRecords()[0].toUri().toString());
        var broken = new NdefRecord(NdefRecord.TNF_WELL_KNOWN, NdefRecord.RTD_TEXT, null, new byte[]{63});
        var multi = new NdefMessage(broken, text.getRecords()[0], url.getRecords()[0]);
        assertEquals(app.getString(R.string.nfc_invalid_record) + "\n\n" + input
                + "\n\nhttps://example.com/path", NfcTags.decode(app, multi));
        assertNull(NfcTags.encode("  ", false));
        assertNull(NfcTags.encode("javascript:alert(1)", true));
        assertNull(NfcTags.encode("https://", true));
    }

    /** 检查只读、消息超出字节容量和标签移开时均未提交数据。 */
    @Test
    public void rejectsUnsafeWrites() {
        Tag tag = ShadowNfcAdapter.createMockTag();
        var message = NfcTags.encode("中文".repeat(10), false);
        TestNdef.writable = false;
        assertEquals(R.string.nfc_read_only, NfcTags.transfer(app, tag, message).status());
        TestNdef.writable = true;
        assertEquals(R.string.nfc_too_large, NfcTags.transfer(app, tag, message).status());
        TestNdef.lost = true;
        assertEquals(R.string.nfc_lost, NfcTags.transfer(app, tag, NfcTags.encode("A", false)).status());
        assertEquals(0, TestNdef.writes);
    }

    /** 用真实页面确认写入并回读，验证第二次扫描默认只读。 */
    @Test
    public void writesOnceThenReads() throws Exception {
        try (var controller = Robolectric.buildActivity(NfcReaderActivity.class).setup()) {
            var ui = ActivityNfcBinding.bind(controller.get().<android.view.ViewGroup>findViewById(android.R.id.content).getChildAt(0));
            assertTrue(reader.isInReaderMode());
            ui.nfcWrite.performClick();
            assertNotNull(ui.nfcInput.getError());
            confirm(ui);
            scan(ui);
            assertEquals(app.getString(R.string.nfc_written), ui.nfcStatus.getText().toString());
            assertEquals("你好", ui.nfcText.getText().toString());
            TestNdef.saved = NfcTags.encode("下一枚", false);
            scan(ui);
            assertEquals("下一枚", ui.nfcText.getText().toString());
            assertEquals(1, TestNdef.writes);
        }
    }

    /** 取消、超时和离开前台都应撤销写入授权。 */
    @Test
    public void cancelsPendingWrites() throws Exception {
        try (var controller = Robolectric.buildActivity(NfcReaderActivity.class).setup()) {
            var ui = ActivityNfcBinding.bind(controller.get().<android.view.ViewGroup>findViewById(android.R.id.content).getChildAt(0));
            confirm(ui);
            ui.nfcWrite.performClick();
            scan(ui);
            confirm(ui);
            shadowOf(Looper.getMainLooper()).idleFor(30, TimeUnit.SECONDS);
            assertEquals(app.getString(R.string.nfc_timeout), ui.nfcStatus.getText().toString());
            scan(ui);
            confirm(ui);
            controller.pause();
            assertFalse(reader.isInReaderMode());
            controller.resume();
            scan(ui);
            assertEquals(0, TestNdef.writes);
        }
    }

    /** 验证硬件缺失或系统开关关闭时仍可进入页面，写入按钮不可用。 */
    @Test
    public void reportsUnavailableNfc() {
        reader.setEnabled(false);
        try (var controller = Robolectric.buildActivity(NfcReaderActivity.class).setup()) {
            var activity = controller.get();
            assertFalse(activity.findViewById(R.id.nfc_write).isEnabled());
            assertEquals(app.getString(R.string.nfc_disabled),
                    activity.<android.widget.TextView>findViewById(R.id.nfc_status).getText());
        }
        ShadowNfcAdapter.setNfcHardwareExists(false);
        try (var controller = Robolectric.buildActivity(NfcReaderActivity.class).setup()) {
            var activity = controller.get();
            assertFalse(activity.findViewById(R.id.nfc_write).isEnabled());
            assertEquals(app.getString(R.string.nfc_unavailable),
                    activity.<android.widget.TextView>findViewById(R.id.nfc_status).getText());
        }
    }

    /** 重新打开页面后查看原始记录，确认前不写卡，确认后按原编码写回全部记录。 */
    @Test
    public void historyReplaysOriginalMessageAndPreservesDraft() throws Exception {
        var original = new NdefMessage(NdefRecord.createTextRecord("en", "Hello"),
                NdefRecord.createUri("https://example.org"));
        try (var controller = Robolectric.buildActivity(NfcReaderActivity.class).setup()) {
            TestNdef.saved = original;
            scan(screen(controller.get()));
        }
        try (var controller = Robolectric.buildActivity(NfcReaderActivity.class).setup()) {
            var ui = screen(controller.get());
            ui.nfcInput.setText("未提交的草稿");
            ui.nfcHistory.performClick();
            awaitHistory(ui, 1);
            assertFalse(reader.isInReaderMode());
            var detail = openRecord(ui, 0);
            assertEquals("Hello\n\nhttps://example.org",
                    detail.<TextView>findViewById(android.R.id.message).getText().toString());
            clickDialog(AlertDialog.BUTTON_POSITIVE);
            assertTrue(reader.isInReaderMode());
            assertTrue(ui.nfcInput.isEnabled());
            assertEquals(0, TestNdef.writes);
            clickDialog(AlertDialog.BUTTON_POSITIVE);
            assertFalse(ui.nfcInput.isEnabled());
            TestNdef.saved = null;
            scan(ui);
            assertArrayEquals(original.toByteArray(), TestNdef.saved.toByteArray());
            assertEquals("未提交的草稿", ui.nfcInput.getText().toString());
            ui.nfcHistory.performClick();
            awaitHistory(ui, 2);
            var list = ui.nfcHistoryList;
            assertEquals("写入", list.getAdapter().getView(0, null, list)
                    .<TextView>findViewById(R.id.history_action).getText());
            assertEquals("读取", list.getAdapter().getView(1, null, list)
                    .<TextView>findViewById(R.id.history_action).getText());
            assertEquals(1, TestNdef.writes);
        }
    }

    /** 删除前可取消，确认后只移除所选记录，重建后仍可浏览和删除最后一条。 */
    @Test
    public void historyDeletesOnlyTheSelectedEntry() throws Exception {
        try (var controller = Robolectric.buildActivity(NfcReaderActivity.class).setup()) {
            var ui = screen(controller.get());
            confirm(ui);
            scan(ui);
            TestNdef.saved = NfcTags.encode("第二条", false);
            scan(ui);
            ui.nfcHistory.performClick();
            awaitHistory(ui, 2);
            openRecord(ui, 0);
            clickDialog(AlertDialog.BUTTON_NEUTRAL);
            clickDialog(AlertDialog.BUTTON_NEGATIVE);
            awaitHistory(ui, 2);
            openRecord(ui, 0);
            clickDialog(AlertDialog.BUTTON_NEUTRAL);
            clickDialog(AlertDialog.BUTTON_POSITIVE);
            awaitHistory(ui, 1);
            controller.recreate();
            ui = screen(controller.get());
            awaitHistory(ui, 1);
            assertEquals("你好", openRecord(ui, 0)
                    .<TextView>findViewById(android.R.id.message).getText().toString());
            clickDialog(AlertDialog.BUTTON_NEUTRAL);
            clickDialog(AlertDialog.BUTTON_POSITIVE);
            awaitHistory(ui, 0);
            assertEquals(View.VISIBLE, ui.nfcHistoryEmpty.getVisibility());
            controller.get().getOnBackPressedDispatcher().onBackPressed();
            assertTrue(reader.isInReaderMode());
            assertEquals("第二条", NfcTags.decode(app, TestNdef.saved));
        }
    }

    /** 关闭 NFC 后仍能查阅历史，列表的摘要长度不会截断详情。 */
    @Test
    public void readsFullHistoryWithNfcDisabled() throws Exception {
        String text = "正文".repeat(160) + "\n最后一行";
        try (var controller = Robolectric.buildActivity(NfcReaderActivity.class).setup()) {
            var ui = screen(controller.get());
            TestNdef.saved = NfcTags.encode(text, false);
            scan(ui);
            controller.pause();
            reader.setEnabled(false);
            controller.resume();
            assertFalse(ui.nfcWrite.isEnabled());
            ui.nfcHistory.performClick();
            awaitHistory(ui, 1);
            assertEquals(text, openRecord(ui, 0)
                    .<TextView>findViewById(android.R.id.message).getText().toString());
            clickDialog(AlertDialog.BUTTON_NEGATIVE);
            assertEquals(0, TestNdef.writes);
        }
    }

    /** 无内容的标签和失败的写入不会留下可重写的历史。 */
    @Test
    public void skipsEmptyReadsAndFailedWrites() throws Exception {
        try (var controller = Robolectric.buildActivity(NfcReaderActivity.class).setup()) {
            var ui = screen(controller.get());
            scan(ui);
            TestNdef.writable = false;
            confirm(ui);
            scan(ui);
            ui.nfcHistory.performClick();
            awaitHistory(ui, 0);
            assertEquals(View.VISIBLE, ui.nfcHistoryEmpty.getVisibility());
        }
    }

    /** 获取页面当前视图的绑定，适用于系统重建后的新实例。 */
    private ActivityNfcBinding screen(NfcReaderActivity activity) {
        return ActivityNfcBinding.bind(activity.<ViewGroup>findViewById(android.R.id.content).getChildAt(0));
    }

    /** 等待后台查询或删除完成并校验列表条数。 */
    private void awaitHistory(ActivityNfcBinding ui, int count) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!ui.nfcHistoryList.isEnabled() && System.nanoTime() < deadline) {
            Thread.sleep(10);
            shadowOf(Looper.getMainLooper()).idle();
        }
        assertTrue(ui.nfcHistoryList.isEnabled());
        assertEquals(View.VISIBLE, ui.nfcHistoryPanel.getVisibility());
        assertEquals(count, ui.nfcHistoryList.getCount());
    }

    /** 点击指定行，等待原始消息加载后返回详情弹窗。 */
    private AlertDialog openRecord(ActivityNfcBinding ui, int position) throws InterruptedException {
        var list = ui.nfcHistoryList;
        list.performItemClick(list.getAdapter().getView(position, null, list), position, position);
        awaitHistory(ui, list.getCount());
        var dialog = (AlertDialog) ShadowDialog.getLatestDialog();
        assertTrue(dialog.isShowing());
        return dialog;
    }

    /** 点击当前对话框中的指定按钮并处理排队的界面更新。 */
    private void clickDialog(int button) {
        ((AlertDialog) ShadowDialog.getLatestDialog()).getButton(button).performClick();
        shadowOf(Looper.getMainLooper()).idle();
    }

    /** 在指定页面输入示例文本并确认一次写入。 */
    private void confirm(ActivityNfcBinding ui) {
        ui.nfcInput.setText("你好");
        ui.nfcWrite.performClick();
        var dialog = (AlertDialog) ShadowDialog.getLatestDialog();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertFalse(ui.nfcInput.isEnabled());
    }

    /** 模拟标签靠近，等待后台传输完成和界面更新。 */
    private void scan(ActivityNfcBinding ui) throws InterruptedException {
        reader.dispatchTagDiscovered(ShadowNfcAdapter.createMockTag());
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (!ui.nfcWrite.isEnabled() && System.nanoTime() < deadline) {
            Thread.sleep(10);
            shadowOf(Looper.getMainLooper()).idle();
        }
        assertTrue(ui.nfcWrite.isEnabled());
        assertTrue(ui.nfcInput.isEnabled());
    }

    @Implements(NdefFormatable.class)
    public static class TestBlank extends ShadowBasicTagTechnology {
        static boolean available;

        /** 只为允许格式化的模拟标签返回技术实例。 */
        @Implementation
        protected static NdefFormatable get(Tag tag) {
            return available ? Shadow.newInstanceOf(NdefFormatable.class) : null;
        }

        /** 记录格式化时写入的首条消息。 */
        @Implementation
        protected void format(NdefMessage message) {
            TestNdef.saved = message;
        }
    }

    @Implements(Ndef.class)
    public static class TestNdef extends ShadowBasicTagTechnology {
        static boolean available, writable, lost;
        static int writes;
        static NdefMessage saved;

        /** 为模拟标签提供可连接的 NDEF 技术实例。 */
        @Implementation
        protected static Ndef get(Tag tag) {
            return available ? Shadow.newInstanceOf(Ndef.class) : null;
        }

        /** 返回测试配置的写保护状态。 */
        @Implementation
        protected boolean isWritable() {
            return writable;
        }

        /** 提供固定的 48 字节容量。 */
        @Implementation
        protected int getMaxSize() {
            return 48;
        }

        /** 返回最近一次保存的消息。 */
        @Implementation
        protected NdefMessage getNdefMessage() {
            return saved;
        }

        /** 模拟标签断开，或保存写入消息并统计次数。 */
        @Implementation
        protected void writeNdefMessage(NdefMessage message) throws TagLostException {
            if (lost) throw new TagLostException();
            saved = message;
            writes++;
        }
    }
}
