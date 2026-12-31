package com.voctex.feature.examples.nfc;

import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.nfc.NdefMessage;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.voctex.R;
import com.voctex.databinding.ActivityNfcBinding;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 默认只读的前台 NFC 工具，每次明确确认后只尝试写入一枚标签。 */
public final class NfcReaderActivity extends AppCompatActivity {
    public static final String EXTRA_OPEN_HISTORY = "com.voctex.nfc.OPEN_HISTORY";
    private static final int FLAGS = NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_NFC_B
            | NfcAdapter.FLAG_READER_NFC_F | NfcAdapter.FLAG_READER_NFC_V;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private ActivityNfcBinding binding;
    private NfcHistoryPanel history;
    private final OnBackPressedCallback historyBack = new OnBackPressedCallback(false) {
        /** 从历史列表返回读写页面，保留尚未提交的输入。 */
        @Override
        public void handleOnBackPressed() {
            showHistory(false);
        }
    };
    private NfcAdapter adapter;
    private AlertDialog confirmation;
    private boolean listening;
    private boolean busy;
    private volatile int session;
    private volatile NdefMessage pending;
    private final Runnable timeout = () -> cancelWrite(R.string.nfc_timeout);
    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        /** 系统开关发生变化时重新检查适配器，关闭 NFC 会取消待写入操作。 */
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshReader();
        }
    };

    /** 绑定读写、历史和系统设置，重建时恢复列表或草稿，不恢复写入授权。 */
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityNfcBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        adapter = NfcAdapter.getDefaultAdapter(this);
        history = new NfcHistoryPanel(this, binding, worker, message -> {
            showHistory(false);
            if (listening) confirmWrite(message);
        });
        getOnBackPressedDispatcher().addCallback(this, historyBack);
        binding.nfcToolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        binding.nfcHistory.setOnClickListener(v -> showHistory(true));
        if ((state != null && state.getBoolean("history"))
                || (state == null && getIntent().getBooleanExtra(EXTRA_OPEN_HISTORY, false))) {
            showHistory(true);
        }
        binding.nfcSettings.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));
            } catch (ActivityNotFoundException e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        binding.nfcUrl.setOnCheckedChangeListener((button, url) -> {
            binding.nfcInput.setError(null);
            binding.nfcInput.setHint(url ? R.string.nfc_url_hint : R.string.nfc_input_hint);
        });
        binding.nfcWrite.setOnClickListener(v -> {
            if (pending == null) prepareWrite();
            else cancelWrite(R.string.nfc_ready);
        });
    }

    /** 保存当前面板，系统重建期间保留历史列表的浏览状态。 */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        out.putBoolean("history", historyBack.isEnabled());
        super.onSaveInstanceState(out);
    }

    /** 切换历史列表与读写表单，浏览记录期间停止扫描。 */
    private void showHistory(boolean visible) {
        historyBack.setEnabled(visible);
        binding.nfcToolbar.setTitle(visible ? R.string.nfc_history : R.string.nfc_title);
        binding.nfcHistory.setVisibility(visible ? View.GONE : View.VISIBLE);
        binding.nfcScroll.setVisibility(visible ? View.GONE : View.VISIBLE);
        binding.nfcHistoryPanel.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            if (binding.nfcInput.hasFocus()) {
                getSystemService(InputMethodManager.class)
                        .hideSoftInputFromWindow(binding.nfcInput.getWindowToken(), 0);
            }
            stopReader();
            history.reload();
        } else {
            refreshReader();
        }
    }

    /** 页面回到前台时检查硬件、系统设置并监听 NFC 状态变化。 */
    @Override
    protected void onResume() {
        super.onResume();
        ContextCompat.registerReceiver(this, stateReceiver,
                new IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED), ContextCompat.RECEIVER_EXPORTED);
        refreshReader();
    }

    /** 只在读写面板可见且适配器可用时注册回调，记录发现标签时的写入请求。 */
    private void refreshReader() {
        if (historyBack.isEnabled()) return;
        if (adapter == null || !adapter.isEnabled()) {
            stopReader();
            binding.nfcSettings.setVisibility(adapter != null ? View.VISIBLE : View.GONE);
            binding.nfcStatus.setText(adapter == null ? R.string.nfc_unavailable : R.string.nfc_disabled);
        } else if (!listening) {
            binding.nfcSettings.setVisibility(View.GONE);
            int current = ++session;
            try {
                adapter.enableReaderMode(this, tag -> {
                    NdefMessage request = pending;
                    runOnUiThread(() -> acceptTag(current, tag, request));
                }, FLAGS, null);
                listening = true;
                binding.nfcStatus.setText(R.string.nfc_ready);
            } catch (UnsupportedOperationException | SecurityException e) {
                binding.nfcStatus.setText(R.string.nfc_unavailable);
            }
        }
        updateControls();
    }

    /** 将表单内容编码为待确认的消息，输入无效时提示用户。 */
    private void prepareWrite() {
        NdefMessage message = NfcTags.encode(binding.nfcInput.getText().toString(), binding.nfcUrl.isChecked());
        if (message == null) {
            binding.nfcInput.setError(getString(binding.nfcUrl.isChecked()
                    ? R.string.nfc_bad_url : R.string.nfc_required));
            binding.nfcInput.requestFocus();
            return;
        }
        confirmWrite(message);
    }

    /** 新消息和历史消息共用覆盖提示，确认后仅允许写入下一枚标签。 */
    private void confirmWrite(NdefMessage message) {
        confirmation = new AlertDialog.Builder(this)
                .setTitle(R.string.nfc_confirm_title)
                .setMessage(getString(R.string.nfc_confirm, message.getByteArrayLength())
                        + "\n\n" + NfcTags.decode(this, message))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.nfc_confirm_write, (dialog, which) -> {
                    if (!listening || confirmation != dialog) return;
                    pending = message;
                    clearResult();
                    binding.nfcStatus.setText(R.string.nfc_waiting);
                    binding.nfcWrite.postDelayed(timeout, 30_000);
                    updateControls();
                }).show();
        confirmation.setOnDismissListener(dialog -> confirmation = null);
    }

    /** 清除一次性写入请求和超时任务，并更新提示与输入状态。 */
    private void cancelWrite(int status) {
        pending = null;
        binding.nfcWrite.removeCallbacks(timeout);
        binding.nfcStatus.setText(status);
        updateControls();
    }

    /** 单次消费写入授权，串行处理标签通信与历史保存，仅在当前会话展示结果。 */
    private void acceptTag(int current, Tag tag, NdefMessage request) {
        if (!listening || current != session || busy || request != pending || confirmation != null) return;
        busy = true;
        cancelWrite(request == null ? R.string.nfc_reading : R.string.nfc_writing);
        clearResult();
        worker.execute(() -> {
            if (current != session) return;
            var result = NfcTags.transfer(getApplicationContext(), tag, request);
            history.save(result, request != null);
            runOnUiThread(() -> {
                if (current != session) return;
                busy = false;
                binding.nfcStatus.setText(result.status());
                showValue(binding.nfcTagInfo, result.info());
                showValue(binding.nfcText, result.content());
                updateControls();
            });
        });
    }

    /** 清除上一枚标签的信息并滚动到当前操作提示。 */
    private void clearResult() {
        showValue(binding.nfcTagInfo, "");
        showValue(binding.nfcText, "");
        binding.nfcScroll.scrollTo(0, 0);
    }

    /** 设置标签信息或内容，仅在有值时占用显示空间。 */
    private void showValue(TextView view, String value) {
        view.setText(value);
        view.setVisibility(value.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** 等待写入时隐藏编辑草稿，只显示取消操作；通信期间禁止切换面板。 */
    private void updateControls() {
        boolean editable = pending == null && !busy;
        binding.nfcHistory.setEnabled(editable);
        int form = pending == null ? View.VISIBLE : View.GONE;
        binding.nfcWriteHeading.setVisibility(form);
        binding.nfcTypes.setVisibility(form);
        binding.nfcInput.setVisibility(form);
        binding.nfcWriteTip.setVisibility(form);
        binding.nfcInput.setEnabled(editable);
        binding.nfcPlain.setEnabled(editable);
        binding.nfcUrl.setEnabled(editable);
        binding.nfcWrite.setEnabled(listening && !busy);
        binding.nfcWrite.setText(pending == null ? R.string.nfc_write : R.string.nfc_cancel);
    }

    /** 使当前回调失效，退出读卡模式并撤销尚未执行的写入。 */
    private void stopReader() {
        session++;
        if (confirmation != null) confirmation.dismiss();
        if (listening) adapter.disableReaderMode(this);
        listening = false;
        busy = false;
        cancelWrite(R.string.nfc_ready);
    }

    /** 页面离开前台时停止监听，返回后默认进入只读状态。 */
    @Override
    protected void onPause() {
        unregisterReceiver(stateReceiver);
        stopReader();
        super.onPause();
    }

    /** 等待已开始的写入和数据库关闭任务完成，再释放工作线程。 */
    @Override
    protected void onDestroy() {
        history.close();
        worker.shutdown();
        super.onDestroy();
    }
}
