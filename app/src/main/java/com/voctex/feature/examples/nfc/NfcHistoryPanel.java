package com.voctex.feature.examples.nfc;

import android.app.Activity;
import android.database.SQLException;
import android.nfc.FormatException;
import android.nfc.NdefMessage;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.voctex.R;
import com.voctex.data.nfc.NfcHistoryDatabase;
import com.voctex.data.nfc.NfcHistoryDatabase.Summary;
import com.voctex.databinding.ActivityNfcBinding;
import com.voctex.databinding.ItemNfcHistoryBinding;

import java.text.DateFormat;
import java.util.Date;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** 历史列表和详情操作，数据库任务与 NFC 通信共用页面的串行工作线程。 */
final class NfcHistoryPanel {
    private final Activity activity;
    private final ActivityNfcBinding ui;
    private final Executor worker;
    private final Consumer<NdefMessage> rewrite;
    private final NfcHistoryDatabase database;
    private final ArrayAdapter<Summary> rows;
    private final DateFormat date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM);
    private AlertDialog dialog;
    private int revision;

    /** 绑定历史面板，用户选择再次写入时将原始消息交还给页面确认。 */
    NfcHistoryPanel(Activity activity, ActivityNfcBinding ui, Executor worker, Consumer<NdefMessage> rewrite) {
        this.activity = activity;
        this.ui = ui;
        this.worker = worker;
        this.rewrite = rewrite;
        database = NfcHistoryDatabase.open(activity);
        rows = new ArrayAdapter<>(activity, R.layout.item_nfc_history) {
            /** 复用列表行，展示操作方向、时间和内容摘要。 */
            @NonNull
            @Override
            public View getView(int position, View row, @NonNull ViewGroup parent) {
                var item = row == null
                        ? ItemNfcHistoryBinding.inflate(LayoutInflater.from(activity), parent, false)
                        : ItemNfcHistoryBinding.bind(row);
                Summary summary = getItem(position);
                item.historyAction.setText(action(summary));
                item.historyTime.setText(date.format(new Date(summary.created)));
                item.historyPreview.setText(summary.preview);
                return item.getRoot();
            }
        };
        ui.nfcHistoryList.setAdapter(rows);
        ui.nfcHistoryList.setEmptyView(ui.nfcHistoryEmpty);
        ui.nfcHistoryList.setOnItemClickListener((parent, view, position, id) -> open(rows.getItem(position)));
    }

    /** 在读写线程保存成功的 NDEF 消息，存储失败不改变实际读写结果。 */
    void save(NfcTags.Result result, boolean written) {
        if (result.message() == null) return;
        String preview = result.content().trim();
        if (preview.length() > 160) preview = preview.substring(0, 160) + "…";
        try {
            database.history().insert(new NfcHistoryDatabase.Entry(System.currentTimeMillis(),
                    written, preview, result.message().toByteArray()));
        } catch (SQLException e) {
            activity.runOnUiThread(() -> Toast.makeText(activity.getApplicationContext(),
                    R.string.nfc_history_save_failed, Toast.LENGTH_SHORT).show());
        }
    }

    /** 重新加载历史列表，只查询摘要。 */
    void reload() {
        query(() -> database.history().list(), items -> {
            rows.setNotifyOnChange(false);
            rows.clear();
            rows.addAll(items);
            rows.notifyDataSetChanged();
        });
    }

    /** 读取所选记录的完整消息，消息损坏时保留删除操作。 */
    private void open(Summary item) {
        query(() -> database.history().message(item.id), bytes -> {
            if (bytes == null) {
                reload();
                return;
            }
            try {
                var message = new NdefMessage(bytes);
                showDetail(item, message, NfcTags.decode(activity, message));
            } catch (FormatException ignored) {
                showDetail(item, null, activity.getString(R.string.nfc_invalid_record));
            }
        });
    }

    /** 在后台访问数据库，仅将最新一次请求的结果提交给仍可见的面板。 */
    private <T> void query(Supplier<T> load, Consumer<T> render) {
        int current = ++revision;
        ui.nfcHistoryList.setEnabled(false);
        worker.execute(() -> {
            try {
                T result = load.get();
                deliver(current, () -> render.accept(result));
            } catch (SQLException e) {
                deliver(current, () -> Toast.makeText(activity, R.string.nfc_history_error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    /** 在主线程检查请求序号和页面状态，恢复列表交互并显示结果。 */
    private void deliver(int current, Runnable display) {
        activity.runOnUiThread(() -> {
            if (current != revision || activity.isFinishing() || activity.isDestroyed()
                    || ui.nfcHistoryPanel.getVisibility() != View.VISIBLE) return;
            ui.nfcHistoryList.setEnabled(true);
            display.run();
        });
    }

    /** 按操作方向返回本地化的读写标题。 */
    private int action(Summary item) {
        return item.written ? R.string.nfc_history_written : R.string.nfc_history_read;
    }

    /** 展示消息全文和字节数，删除需要二次确认，重写仅传递有效原文。 */
    private void showDetail(Summary item, NdefMessage message, String content) {
        String title = activity.getString(R.string.nfc_history_info, activity.getString(action(item)),
                date.format(new Date(item.created)), message == null ? 0 : message.getByteArrayLength());
        var builder = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(content)
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(R.string.nfc_history_delete, (d, which) -> confirmDelete(item));
        if (message != null) {
            builder.setPositiveButton(R.string.nfc_history_rewrite, (d, which) -> rewrite.accept(message));
        }
        showDialog(builder);
    }

    /** 确认后按主键删除当前记录，仅在数据库操作完成后更新列表。 */
    private void confirmDelete(Summary item) {
        showDialog(new AlertDialog.Builder(activity)
                .setMessage(R.string.nfc_history_confirm_delete)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.nfc_history_delete, (d, button) ->
                        query(() -> database.history().delete(item.id), count -> rows.remove(item))));
    }

    /** 保留当前弹窗以便销毁时关闭，弹窗消失后释放消息引用。 */
    private void showDialog(AlertDialog.Builder builder) {
        dialog = builder.show();
        dialog.setOnDismissListener(closed -> {
            if (dialog == closed) dialog = null;
        });
    }

    /** 页面销毁时关闭弹窗，等待队列中的历史写入完成再关闭数据库。 */
    void close() {
        if (dialog != null) dialog.dismiss();
        worker.execute(database::close);
    }
}
