package com.voctex.feature.notes;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.voctex.R;
import com.voctex.core.widget.KeplerToolbar;
import com.voctex.databinding.ActivityNotesBinding;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** 备忘录列表和全屏编辑页。负主键表示列表，零表示新建；编辑页展示并支持调整记录日期与时间。 */
public final class NotesActivity extends AppCompatActivity {
    static final String EXTRA_NOTE_ID = "com.voctex.notes.NOTE_ID";
    public static final String EXTRA_CREATE_NEW = "com.voctex.notes.CREATE_NEW";
    public static final String EXTRA_NOTE_DATE = "com.voctex.notes.NOTE_DATE";
    private long pendingId;
    private NotesViewModel model;
    private ListView list;
    private View empty, editor, delete;
    private KeplerToolbar toolbar;
    private TextView action, start, message;
    private Button dateButton, timeButton;
    private EditText title, body;
    private long editingId = -1;
    private String originalTitle = "", originalBody = "";
    private long originalTimestamp;
    private long editingTimestamp;

    /** 通过 View Binding 绑定编辑操作，优先恢复草稿，否则按记录页传来的主键或日期打开编辑。 */
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        pendingId = state == null ? getIntent().getLongExtra(EXTRA_NOTE_ID, 0)
                : state.getLong(EXTRA_NOTE_ID);
        var binding = ActivityNotesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        list = binding.notesList;
        empty = binding.notesEmpty;
        editor = binding.notesEditor;
        delete = binding.notesDelete;
        title = binding.notesTitle;
        body = binding.notesBody;
        toolbar = binding.notesToolbar;
        action = binding.notesAction;
        start = binding.notesStart;
        message = binding.notesMessage;
        dateButton = binding.notesDate;
        timeButton = binding.notesTime;

        model = NotesViewModel.forPage(this, getApplication());
        NoteAdapter adapter = new NoteAdapter(this);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, row, position, id) -> model.open(adapter.getItem(position).id));
        toolbar.setOnBackClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            /** 统一处理工具栏返回和系统返回，避免跳过草稿确认。 */
            @Override public void handleOnBackPressed() {
                handleBack();
            }
        });
        dateButton.setOnClickListener(v -> pickDate());
        timeButton.setOnClickListener(v -> pickTime());
        start.setOnClickListener(v -> {
            if (model.rows.getValue() == null) model.refresh();
            else edit(0, "", "", System.currentTimeMillis());
        });
        action.setOnClickListener(v -> {
            if (editingId < 0) edit(0, "", "", System.currentTimeMillis());
            else save();
        });
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage(R.string.notes_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.notes_delete, (dialog, which) ->
                        model.write(editingId, null, null, editingTimestamp, true)).show());
        if (state != null && state.containsKey("editingId")) {
            long restoredOriginal = state.getLong("originalTimestamp", System.currentTimeMillis());
            long restoredEditing = state.getLong("editingTimestamp", restoredOriginal);
            edit(state.getLong("editingId"), state.getString("originalTitle", ""),
                    state.getString("originalBody", ""), restoredOriginal);
            editingTimestamp = restoredEditing;
            renderDateTime();
        } else if (state == null && getIntent().getBooleanExtra(EXTRA_CREATE_NEW, false)) {
            long initialTime = getIntent().getLongExtra(EXTRA_NOTE_DATE, System.currentTimeMillis());
            edit(0, "", "", initialTime);
        }
        model.rows.observe(this, rows -> {
            adapter.setNotifyOnChange(false);
            adapter.clear();
            adapter.addAll(rows);
            adapter.notifyDataSetChanged();
            render();
        });
        model.opened.observe(this, note -> {
            if (note == null) return;
            model.consumeOpenedNote();
            edit(note.id, note.title, note.body, note.updated);
        });
        model.result.observe(this, result -> {
            if (result == NotesViewModel.Result.READY && pendingId > 0) {
                long id = pendingId;
                pendingId = 0;
                model.open(id);
            } else if (result == NotesViewModel.Result.SAVED) {
                closeEditor();
                if (!isFinishing()) model.refresh();
            } else {
                if (result == NotesViewModel.Result.ERROR) {
                    Toast.makeText(this, R.string.notes_error, Toast.LENGTH_SHORT).show();
                }
                render();
            }
        });
    }

    /** 保留待加载主键、原始记录及编辑中的时间戳，编辑框草稿由系统保存。 */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        out.putLong(EXTRA_NOTE_ID, pendingId);
        if (editingId >= 0) {
            out.putLong("editingId", editingId);
            out.putString("originalTitle", originalTitle);
            out.putString("originalBody", originalBody);
            out.putLong("originalTimestamp", originalTimestamp);
            out.putLong("editingTimestamp", editingTimestamp);
        }
        super.onSaveInstanceState(out);
    }

    /** 按加载结果和编辑状态切换可见区域，提交中禁止重复操作。 */
    private void render() {
        boolean editing = editingId >= 0;
        boolean busy = model.result.getValue() == NotesViewModel.Result.BUSY;
        boolean failed = model.rows.getValue() == null && model.result.getValue() == NotesViewModel.Result.ERROR;
        boolean noNotes = model.rows.getValue() != null && model.rows.getValue().isEmpty();
        list.setVisibility(editing || failed || noNotes ? View.GONE : View.VISIBLE);
        empty.setVisibility(!editing && (failed || noNotes) ? View.VISIBLE : View.GONE);
        message.setText(failed ? R.string.notes_error : R.string.notes_empty);
        start.setText(failed ? R.string.notes_retry : R.string.notes_start);
        editor.setVisibility(editing ? View.VISIBLE : View.GONE);
        delete.setVisibility(editingId > 0 ? View.VISIBLE : View.GONE);
        toolbar.setTitle(!editing ? R.string.notes : editingId == 0 ? R.string.notes_create : R.string.notes_edit);
        action.setText(editing ? R.string.notes_save : R.string.notes_add);
        if (editing) {
            renderDateTime();
        }
        for (View control : new View[]{list, start, delete, title, body, action, dateButton, timeButton}) {
            control.setEnabled(!busy);
        }
    }

    /** 渲染编辑页顶部的日期（含星期）与时间，方便随时确认归属日期。 */
    private void renderDateTime() {
        Date current = new Date(editingTimestamp);
        String datePattern = android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "yyyyMMMdEEE");
        dateButton.setText(new SimpleDateFormat(datePattern, Locale.getDefault()).format(current));
        timeButton.setText(DateFormat.getTimeInstance(DateFormat.SHORT).format(current));
    }

    /** 弹出日期选择器修改当前备忘录归属日期，同时保留原有时分秒。 */
    private void pickDate() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(editingTimestamp);
        new DatePickerDialog(this, (picker, year, month, dayOfMonth) -> {
            Calendar updated = Calendar.getInstance();
            updated.setTimeInMillis(editingTimestamp);
            updated.set(year, month, dayOfMonth);
            editingTimestamp = updated.getTimeInMillis();
            renderDateTime();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    /** 弹出时间选择器修改当前备忘录时刻，同时保留原有年月日。 */
    private void pickTime() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(editingTimestamp);
        boolean is24Hour = android.text.format.DateFormat.is24HourFormat(this);
        new TimePickerDialog(this, (picker, hourOfDay, minute) -> {
            Calendar updated = Calendar.getInstance();
            updated.setTimeInMillis(editingTimestamp);
            updated.set(Calendar.HOUR_OF_DAY, hourOfDay);
            updated.set(Calendar.MINUTE, minute);
            updated.set(Calendar.SECOND, 0);
            updated.set(Calendar.MILLISECOND, 0);
            editingTimestamp = updated.getTimeInMillis();
            renderDateTime();
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), is24Hour).show();
    }

    /** 用完整标题、正文和记录时间初始化编辑框，主键为零表示新备忘录。 */
    private void edit(long id, String name, String text, long timestamp) {
        editingId = id;
        originalTitle = name;
        originalBody = text;
        originalTimestamp = timestamp;
        editingTimestamp = timestamp;
        title.setText(name);
        body.setText(text);
        body.setError(null);
        render();
    }

    /** 拒绝全空记录，保留正文原有的空格和换行，并写入当前选定日期时间。 */
    private void save() {
        String name = title.getText().toString().trim();
        String text = body.getText().toString();
        if (name.isEmpty() && text.trim().isEmpty()) {
            body.requestFocus();
            body.setError(getString(R.string.notes_required));
            return;
        }
        model.write(editingId, name, text, editingTimestamp, false);
    }

    /** 收起输入法并返回来源页，记录页入口无需再经过全部备忘录列表。 */
    private void closeEditor() {
        InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (keyboard != null) {
            keyboard.hideSoftInputFromWindow(body.getWindowToken(), 0);
        }
        if (getIntent().hasExtra(EXTRA_NOTE_ID) || getIntent().getBooleanExtra(EXTRA_CREATE_NEW, false)) {
            finish();
            return;
        }
        editingId = -1;
        title.setText("");
        body.setText("");
        render();
    }

    /** 返回列表前确认是否舍弃修改（含日期时间变更），列表状态下返回来源页。 */
    private void handleBack() {
        if (editingId < 0) {
            finish();
        } else if (model.result.getValue() != NotesViewModel.Result.BUSY) {
            boolean unchanged = originalTitle.contentEquals(title.getText())
                    && originalBody.contentEquals(body.getText())
                    && originalTimestamp == editingTimestamp;
            if (unchanged) {
                closeEditor();
            } else {
                new AlertDialog.Builder(this).setMessage(R.string.notes_discard)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.notes_leave, (dialog, which) -> closeEditor()).show();
            }
        }
    }
}
