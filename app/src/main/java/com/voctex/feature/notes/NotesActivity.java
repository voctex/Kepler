package com.voctex.feature.notes;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.voctex.R;
import com.voctex.databinding.ActivityNotesBinding;

/** 备忘录列表和全屏编辑页。负主键表示列表，零表示新建。 */
public final class NotesActivity extends AppCompatActivity {
    static final String EXTRA_NOTE_ID = "com.voctex.notes.NOTE_ID";
    private long pendingId;
    private NotesViewModel model;
    private ListView list;
    private View empty, editor, delete;
    private TextView heading, action, start, message;
    private EditText title, body;
    private long editingId = -1;
    private String originalTitle = "", originalBody = "";

    /** 通过 View Binding 绑定编辑操作，优先恢复草稿，否则按日历传来的主键打开全文。 */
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
        heading = binding.notesHeading;
        action = binding.notesAction;
        start = binding.notesStart;
        message = binding.notesMessage;
        model = NotesViewModel.forPage(this, getApplication());
        NoteAdapter adapter = new NoteAdapter(this);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, row, position, id) -> model.open(adapter.getItem(position).id));
        binding.notesBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            /** 统一处理工具栏返回和系统返回，避免跳过草稿确认。 */
            @Override
            public void handleOnBackPressed() {
                handleBack();
            }
        });
        start.setOnClickListener(v -> {
            if (model.rows.getValue() == null) model.refresh();
            else edit(0, "", "");
        });
        action.setOnClickListener(v -> {
            if (editingId < 0) edit(0, "", "");
            else save();
        });
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage(R.string.notes_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.notes_delete, (dialog, which) ->
                        model.write(editingId, null, null, true)).show());
        if (state != null && state.containsKey("editingId")) {
            edit(state.getLong("editingId"), state.getString("originalTitle"), state.getString("originalBody"));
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
            edit(note.id, note.title, note.body);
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

    /** 保留待加载的日历主键和原始记录，编辑框草稿由系统保存。 */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        out.putLong(EXTRA_NOTE_ID, pendingId);
        if (editingId >= 0) {
            out.putLong("editingId", editingId);
            out.putString("originalTitle", originalTitle);
            out.putString("originalBody", originalBody);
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
        heading.setText(!editing ? R.string.notes : editingId == 0 ? R.string.notes_create : R.string.notes_edit);
        action.setText(editing ? R.string.notes_save : R.string.notes_add);
        for (View control : new View[]{list, start, delete, title, body, action}) {
            control.setEnabled(!busy);
        }
    }

    /** 用完整标题和正文初始化编辑框，主键为零表示新备忘录。 */
    private void edit(long id, String name, String text) {
        editingId = id;
        originalTitle = name;
        originalBody = text;
        title.setText(name);
        body.setText(text);
        body.setError(null);
        render();
    }

    /** 拒绝全空记录，保留正文原有的空格和换行。 */
    private void save() {
        String name = title.getText().toString().trim();
        String text = body.getText().toString();
        if (name.isEmpty() && text.trim().isEmpty()) {
            body.requestFocus();
            body.setError(getString(R.string.notes_required));
            return;
        }
        model.write(editingId, name, text, false);
    }

    /** 收起输入法并返回来源页，日历入口无需再经过全部备忘录列表。 */
    private void closeEditor() {
        InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        keyboard.hideSoftInputFromWindow(body.getWindowToken(), 0);
        if (getIntent().hasExtra(EXTRA_NOTE_ID)) {
            finish();
            return;
        }
        editingId = -1;
        title.setText("");
        body.setText("");
        render();
    }

    /** 返回列表前确认是否舍弃修改，列表状态下返回推荐页。 */
    private void handleBack() {
        if (editingId < 0) {
            finish();
        } else if (model.result.getValue() != NotesViewModel.Result.BUSY) {
            if (originalTitle.contentEquals(title.getText()) && originalBody.contentEquals(body.getText())) {
                closeEditor();
            } else {
                new AlertDialog.Builder(this).setMessage(R.string.notes_discard)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.notes_leave, (dialog, which) -> closeEditor()).show();
            }
        }
    }
}
