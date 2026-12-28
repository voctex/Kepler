package com.voctex.feature.notes;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.voctex.R;
import com.voctex.data.notes.Note;

import java.text.DateFormat;
import java.util.Date;

/** 备忘录列表和日历共用的摘要行。 */
final class NoteAdapter extends ArrayAdapter<Note> {
    private final DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);

    /** 创建使用当前语言日期格式的列表适配器。 */
    NoteAdapter(Context context) {
        super(context, R.layout.item_note);
    }

    /** 复用行视图，展示标题、最多两行摘要和本地修改时间。 */
    @NonNull
    @Override
    public View getView(int position, View row, @NonNull ViewGroup parent) {
        if (row == null) row = android.view.LayoutInflater.from(getContext())
                .inflate(R.layout.item_note, parent, false);
        Note note = getItem(position);
        TextView name = row.findViewById(R.id.note_name);
        TextView preview = row.findViewById(R.id.note_preview);
        TextView time = row.findViewById(R.id.note_time);
        name.setText(note.title.isEmpty() ? getContext().getString(R.string.notes_untitled) : note.title);
        preview.setText(note.body.trim());
        preview.setVisibility(preview.length() == 0 ? View.GONE : View.VISIBLE);
        time.setText(format.format(new Date(note.updated)));
        return row;
    }
}
