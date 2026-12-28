package com.voctex.feature.notes;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.voctex.R;
import com.voctex.data.notes.Note;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** 按本地最后修改日期展示备忘录，周起始日跟随系统地区。 */
public final class CalendarFragment extends Fragment {
    private final Calendar selected = Calendar.getInstance();
    private NotesViewModel model;
    private NoteAdapter adapter;

    /** 指定日历布局，使用与数据库更新时间相同的系统时钟初始化今天。 */
    public CalendarFragment() {
        super(R.layout.fragment_calendar);
        selected.setTimeInMillis(System.currentTimeMillis());
    }

    /** 恢复选中日期，创建七个日期按钮并绑定备忘录列表。 */
    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        if (state != null) selected.setTimeInMillis(state.getLong("selected", selected.getTimeInMillis()));
        model = NotesViewModel.forPage(this, requireActivity().getApplication());
        adapter = new NoteAdapter(requireContext());
        ListView list = view.findViewById(R.id.calendar_list);
        list.setAdapter(adapter);
        list.setEmptyView(view.findViewById(R.id.calendar_empty));
        list.setOnItemClickListener((parent, row, position, id) ->
                startActivity(new Intent(requireContext(), NotesActivity.class)
                        .putExtra(NotesActivity.EXTRA_NOTE_ID, adapter.getItem(position).id.longValue())));
        LinearLayout week = view.findViewById(R.id.calendar_week);
        for (int i = 0; i < 7; i++) {
            getLayoutInflater().inflate(R.layout.item_calendar_day, week, true);
        }
        view.findViewById(R.id.calendar_previous).setOnClickListener(v -> shift(-7));
        view.findViewById(R.id.calendar_next).setOnClickListener(v -> shift(7));
        view.findViewById(R.id.calendar_today).setOnClickListener(v -> {
            selected.setTimeInMillis(System.currentTimeMillis());
            render();
        });
        view.findViewById(R.id.calendar_date).setOnClickListener(v ->
                new DatePickerDialog(requireContext(), (picker, year, month, day) -> {
                    selected.set(year, month, day);
                    render();
                }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH),
                        selected.get(Calendar.DAY_OF_MONTH)).show());
        model.rows.observe(getViewLifecycleOwner(), rows -> render());
        model.result.observe(getViewLifecycleOwner(), result -> render());
    }

    /** 返回日历时重新查询，反映其他页面保存或删除的记录。 */
    @Override
    public void onResume() {
        super.onResume();
        model.refresh();
    }

    /** 为页面重建保留用户选中的日期。 */
    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("selected", selected.getTimeInMillis());
    }

    /** 释放带有页面上下文的列表适配器。 */
    @Override
    public void onDestroyView() {
        adapter = null;
        super.onDestroyView();
    }

    /** 按自然日移动选择，跨越月末或夏令时仍保持正确日期。 */
    private void shift(int days) {
        selected.add(Calendar.DAY_OF_MONTH, days);
        render();
    }

    /** 在本地午夜划分七天，标记有记录的日期并显示选中日的摘要。 */
    private void render() {
        View view = requireView();
        TextView date = view.findViewById(R.id.calendar_date);
        date.setText(DateFormat.getDateInstance(DateFormat.MEDIUM).format(selected.getTime()));
        LinearLayout week = view.findViewById(R.id.calendar_week);
        Calendar day = (Calendar) selected.clone();
        int index = (day.get(Calendar.DAY_OF_WEEK) - day.getFirstDayOfWeek() + 7) % 7;
        day.add(Calendar.DAY_OF_MONTH, -index);
        day.set(Calendar.HOUR_OF_DAY, 0);
        day.set(Calendar.MINUTE, 0);
        day.set(Calendar.SECOND, 0);
        day.set(Calendar.MILLISECOND, 0);
        long[] bounds = new long[8];
        for (int i = 0; i < bounds.length; i++) {
            bounds[i] = day.getTimeInMillis();
            day.add(Calendar.DAY_OF_MONTH, 1);
        }
        List<Note> rows = model.rows.getValue();
        if (rows == null) rows = Collections.emptyList();
        boolean[] marked = new boolean[7];
        adapter.setNotifyOnChange(false);
        adapter.clear();
        for (Note note : rows) {
            if (note.updated < bounds[0] || note.updated >= bounds[7]) continue;
            int slot = 0;
            while (note.updated >= bounds[slot + 1]) slot++;
            marked[slot] = true;
            if (slot == index) adapter.add(note);
        }
        adapter.notifyDataSetChanged();
        DateFormat full = DateFormat.getDateInstance(DateFormat.FULL);
        java.text.SimpleDateFormat label = new java.text.SimpleDateFormat("EEE\nd", java.util.Locale.getDefault());
        for (int i = 0; i < 7; i++) {
            TextView button = (TextView) week.getChildAt(i);
            day.setTimeInMillis(bounds[i]);
            String description = full.format(day.getTime());
            button.setContentDescription(marked[i] ? getString(R.string.calendar_marked, description) : description);
            button.setText(label.format(day.getTime()) + (marked[i] ? "\n•" : "\n"));
            button.setSelected(i == index);
            int offset = i - index;
            button.setOnClickListener(v -> shift(offset));
        }
        TextView count = view.findViewById(R.id.calendar_count);
        count.setText(getString(R.string.calendar_notes, adapter.getCount()));
        TextView empty = view.findViewById(R.id.calendar_empty);
        empty.setText(model.result.getValue() == NotesViewModel.Result.ERROR
                ? R.string.notes_error : R.string.calendar_empty);
    }
}
