package com.voctex.feature.notes;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.voctex.R;
import com.voctex.feature.examples.nfc.NfcReaderActivity;
import com.voctex.feature.notes.RecordsViewModel.RecordItem;
import com.voctex.feature.notes.RecordsViewModel.Snapshot;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 「记录」时间轴页：支持周/月日历切换、月度统计、备忘录与 NFC 历史整合以及快捷新建备忘录。 */
public final class CalendarFragment extends Fragment {
    private static final String STATE_SELECTED = "selected";
    private static final String STATE_MONTH_MODE = "month_mode";
    private static final String STATE_FILTER = "filter";

    private enum Filter {
        ALL(R.id.record_filter_all),
        NOTES(R.id.record_filter_notes),
        NFC(R.id.record_filter_nfc);

        final int viewId;

        Filter(int viewId) {
            this.viewId = viewId;
        }
    }

    private final Calendar selected = Calendar.getInstance();
    private boolean monthMode;
    private Filter filter = Filter.ALL;
    private RecordsViewModel model;
    private RecordAdapter adapter;

    /** 指定记录页布局，使用系统当前时间初始化选中日期。 */
    public CalendarFragment() {
        super(R.layout.fragment_calendar);
        selected.setTimeInMillis(System.currentTimeMillis());
    }

    /** 恢复日期、周/月视图和筛选状态，初始化日历格子与统一时间轴列表。 */
    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        if (state != null) {
            selected.setTimeInMillis(state.getLong(STATE_SELECTED, selected.getTimeInMillis()));
            monthMode = state.getBoolean(STATE_MONTH_MODE, false);
            filter = Filter.valueOf(state.getString(STATE_FILTER, Filter.ALL.name()));
        }
        model = RecordsViewModel.forPage(this, requireActivity().getApplication());
        adapter = new RecordAdapter(requireContext());

        ListView list = view.findViewById(R.id.calendar_list);
        list.setAdapter(adapter);
        list.setEmptyView(view.findViewById(R.id.calendar_empty_group));
        list.setOnItemClickListener((parent, row, position, id) -> openItem(adapter.getItem(position)));

        LinearLayout week = view.findViewById(R.id.calendar_week);
        for (int i = 0; i < 7; i++) {
            getLayoutInflater().inflate(R.layout.item_calendar_day, week, true);
        }
        buildMonthGrid(view);

        View.OnClickListener createNote = v -> startActivity(new Intent(requireContext(), NotesActivity.class)
                .putExtra(NotesActivity.EXTRA_CREATE_NEW, true)
                .putExtra(NotesActivity.EXTRA_NOTE_DATE, selectedDateWithCurrentTime()));
        view.findViewById(R.id.calendar_add_note).setOnClickListener(createNote);
        view.findViewById(R.id.calendar_empty_create).setOnClickListener(createNote);

        view.findViewById(R.id.calendar_previous).setOnClickListener(v -> shiftPeriod(-1));
        view.findViewById(R.id.calendar_next).setOnClickListener(v -> shiftPeriod(1));
        view.findViewById(R.id.calendar_toggle_view).setOnClickListener(v -> {
            monthMode = !monthMode;
            render();
        });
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

        for (Filter option : Filter.values()) {
            view.findViewById(option.viewId).setOnClickListener(v -> {
                filter = option;
                render();
            });
        }

        model.snapshot.observe(getViewLifecycleOwner(), snapshot -> render());
        render();
    }

    /** 返回记录页时重新查询，立即反映新建备忘录或 NFC 读写产生的新记录。 */
    @Override
    public void onResume() {
        super.onResume();
        model.refresh();
    }

    /** 页面重建时保留选中日期、周/月视图状态和类型筛选。 */
    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong(STATE_SELECTED, selected.getTimeInMillis());
        out.putBoolean(STATE_MONTH_MODE, monthMode);
        out.putString(STATE_FILTER, filter.name());
    }

    /** 释放带有页面上下文的列表适配器。 */
    @Override
    public void onDestroyView() {
        adapter = null;
        super.onDestroyView();
    }

    /** 预先构建 7 列星期表头与 6×7 月历网格，切换月份时直接复用视图。 */
    private void buildMonthGrid(View root) {
        LinearLayout header = root.findViewById(R.id.calendar_month_header);
        SimpleDateFormat weekdayFormat = new SimpleDateFormat("EEE", Locale.getDefault());
        Calendar probe = Calendar.getInstance();
        int firstDay = probe.getFirstDayOfWeek();
        probe.set(Calendar.DAY_OF_WEEK, firstDay);
        int muted = ContextCompat.getColor(requireContext(), R.color.home_muted);
        for (int i = 0; i < 7; i++) {
            TextView label = new TextView(requireContext());
            label.setGravity(Gravity.CENTER);
            label.setTextSize(12f);
            label.setTextColor(muted);
            label.setText(weekdayFormat.format(probe.getTime()));
            header.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            probe.add(Calendar.DAY_OF_MONTH, 1);
        }

        LinearLayout grid = root.findViewById(R.id.calendar_month_grid);
        for (int weekRow = 0; weekRow < 6; weekRow++) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 7; col++) {
                getLayoutInflater().inflate(R.layout.item_calendar_month_day, row, true);
            }
            grid.addView(row, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
    }

    /** 按周视图或月视图向前/向后翻页。 */
    private void shiftPeriod(int delta) {
        if (monthMode) {
            selected.add(Calendar.MONTH, delta);
        } else {
            selected.add(Calendar.DAY_OF_MONTH, delta * 7);
        }
        render();
    }

    /** 按自然日移动选中日期。 */
    private void shiftDays(int days) {
        selected.add(Calendar.DAY_OF_MONTH, days);
        render();
    }

    /** 打开备忘录编辑页或 NFC 历史记录页。 */
    private void openItem(RecordItem item) {
        if (item == null) {
            return;
        }
        if (item.kind == RecordItem.Kind.NOTE) {
            startActivity(new Intent(requireContext(), NotesActivity.class)
                    .putExtra(NotesActivity.EXTRA_NOTE_ID, item.id));
        } else {
            startActivity(new Intent(requireContext(), NfcReaderActivity.class)
                    .putExtra(NfcReaderActivity.EXTRA_OPEN_HISTORY, true));
        }
    }

    /** 统一渲染月度统计、周/月日历、类型筛选与当日时间轴列表。 */
    private void render() {
        View view = getView();
        if (view == null || adapter == null) {
            return;
        }
        Snapshot snapshot = model.snapshot.getValue();
        List<RecordItem> allItems = snapshot == null ? Collections.emptyList() : snapshot.items;
        int totalNotes = snapshot == null ? 0 : snapshot.totalNotes;
        boolean loadError = snapshot != null && snapshot.error;

        for (Filter option : Filter.values()) {
            view.findViewById(option.viewId).setSelected(option == filter);
        }

        renderStats(view, allItems, totalNotes);
        renderCalendarHeader(view);

        Set<Integer> markedDays = collectMarkedDays(allItems);
        View weekView = view.findViewById(R.id.calendar_week);
        View monthView = view.findViewById(R.id.calendar_month);
        weekView.setVisibility(monthMode ? View.GONE : View.VISIBLE);
        monthView.setVisibility(monthMode ? View.VISIBLE : View.GONE);
        renderWeekStrip((LinearLayout) weekView, markedDays);
        if (monthMode) {
            renderMonthGrid(view.findViewById(R.id.calendar_month_grid), markedDays);
        }

        Calendar dayStart = startOfDay(selected);
        long startMs = dayStart.getTimeInMillis();
        dayStart.add(Calendar.DAY_OF_MONTH, 1);
        long endMs = dayStart.getTimeInMillis();

        adapter.setNotifyOnChange(false);
        adapter.clear();
        for (RecordItem item : allItems) {
            if (item.timestamp >= startMs && item.timestamp < endMs && matchesFilter(item)) {
                adapter.add(item);
            }
        }
        adapter.notifyDataSetChanged();

        TextView count = view.findViewById(R.id.calendar_count);
        count.setText(getString(R.string.calendar_notes, adapter.getCount()));

        TextView empty = view.findViewById(R.id.calendar_empty);
        if (loadError) {
            empty.setText(R.string.notes_error);
        } else {
            empty.setText(switch (filter) {
                case ALL -> R.string.calendar_empty;
                case NOTES -> R.string.calendar_empty_notes;
                case NFC -> R.string.calendar_empty_nfc;
            });
        }
        view.findViewById(R.id.calendar_empty_create)
                .setVisibility(filter == Filter.NFC ? View.GONE : View.VISIBLE);
    }

    /** 统计当前所在月份的记录总数、活跃天数以及全量备忘录总数。 */
    private void renderStats(View view, List<RecordItem> allItems, int totalNotes) {
        Calendar monthStart = startOfDay(selected);
        monthStart.set(Calendar.DAY_OF_MONTH, 1);
        long startMs = monthStart.getTimeInMillis();
        monthStart.add(Calendar.MONTH, 1);
        long endMs = monthStart.getTimeInMillis();

        int monthCount = 0;
        boolean[] seenDays = new boolean[32];
        int activeDays = 0;
        Calendar cursor = Calendar.getInstance();
        for (RecordItem item : allItems) {
            if (item.timestamp >= startMs && item.timestamp < endMs) {
                monthCount++;
                cursor.setTimeInMillis(item.timestamp);
                int dayOfMonth = cursor.get(Calendar.DAY_OF_MONTH);
                if (!seenDays[dayOfMonth]) {
                    seenDays[dayOfMonth] = true;
                    activeDays++;
                }
            }
        }
        ((TextView) view.findViewById(R.id.records_stat_month_value)).setText(String.valueOf(monthCount));
        ((TextView) view.findViewById(R.id.records_stat_days_value)).setText(String.valueOf(activeDays));
        ((TextView) view.findViewById(R.id.records_stat_notes_value)).setText(String.valueOf(totalNotes));
    }

    /** 更新日期标题、翻页无障碍描述及周/月切换按钮文案。 */
    private void renderCalendarHeader(View view) {
        Button dateButton = view.findViewById(R.id.calendar_date);
        if (monthMode) {
            String pattern = android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "yyyyMMM");
            dateButton.setText(new SimpleDateFormat(pattern, Locale.getDefault()).format(selected.getTime()));
        } else {
            dateButton.setText(DateFormat.getDateInstance(DateFormat.MEDIUM).format(selected.getTime()));
        }
        Button toggle = view.findViewById(R.id.calendar_toggle_view);
        toggle.setText(monthMode ? R.string.records_view_week : R.string.records_view_month);
        view.findViewById(R.id.calendar_previous).setContentDescription(
                getString(monthMode ? R.string.calendar_previous_month : R.string.calendar_previous));
        view.findViewById(R.id.calendar_next).setContentDescription(
                getString(monthMode ? R.string.calendar_next_month : R.string.calendar_next));
    }

    /** 渲染 7 天周条并高亮选中日与有记录圆点。 */
    private void renderWeekStrip(LinearLayout week, Set<Integer> markedDays) {
        Calendar day = startOfDay(selected);
        int selectedIndex = (day.get(Calendar.DAY_OF_WEEK) - day.getFirstDayOfWeek() + 7) % 7;
        day.add(Calendar.DAY_OF_MONTH, -selectedIndex);
        DateFormat full = DateFormat.getDateInstance(DateFormat.FULL);
        SimpleDateFormat label = new SimpleDateFormat("EEE\nd", Locale.getDefault());
        for (int i = 0; i < 7; i++) {
            TextView button = (TextView) week.getChildAt(i);
            boolean marked = markedDays.contains(dayKey(day));
            String description = full.format(day.getTime());
            button.setContentDescription(marked ? getString(R.string.calendar_marked, description) : description);
            button.setText(label.format(day.getTime()) + (marked ? "\n•" : "\n"));
            button.setSelected(i == selectedIndex);
            int offset = i - selectedIndex;
            button.setOnClickListener(v -> shiftDays(offset));
            day.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    /** 渲染当月完整日历网格，按实际周数自动隐藏多余尾行，非本月日期淡化显示。 */
    private void renderMonthGrid(LinearLayout grid, Set<Integer> markedDays) {
        int currentYear = selected.get(Calendar.YEAR);
        int currentMonth = selected.get(Calendar.MONTH);
        int selectedKey = dayKey(selected);

        Calendar firstOfMonth = startOfDay(selected);
        firstOfMonth.set(Calendar.DAY_OF_MONTH, 1);
        int leadingBlanks = (firstOfMonth.get(Calendar.DAY_OF_WEEK) - firstOfMonth.getFirstDayOfWeek() + 7) % 7;
        int daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH);
        int visibleRows = (leadingBlanks + daysInMonth + 6) / 7;

        Calendar cell = (Calendar) firstOfMonth.clone();
        cell.add(Calendar.DAY_OF_MONTH, -leadingBlanks);
        DateFormat full = DateFormat.getDateInstance(DateFormat.FULL);

        for (int rowIndex = 0; rowIndex < 6; rowIndex++) {
            LinearLayout row = (LinearLayout) grid.getChildAt(rowIndex);
            if (rowIndex >= visibleRows) {
                row.setVisibility(View.GONE);
                continue;
            }
            row.setVisibility(View.VISIBLE);
            for (int col = 0; col < 7; col++) {
                TextView button = (TextView) row.getChildAt(col);
                int key = dayKey(cell);
                boolean inMonth = cell.get(Calendar.YEAR) == currentYear && cell.get(Calendar.MONTH) == currentMonth;
                boolean marked = markedDays.contains(key);
                String description = full.format(cell.getTime());
                button.setContentDescription(marked ? getString(R.string.calendar_marked, description) : description);
                button.setText(cell.get(Calendar.DAY_OF_MONTH) + (marked ? "\n•" : "\n"));
                button.setAlpha(inMonth ? 1f : 0.35f);
                button.setSelected(key == selectedKey);
                final int targetYear = cell.get(Calendar.YEAR);
                final int targetMonth = cell.get(Calendar.MONTH);
                final int targetDay = cell.get(Calendar.DAY_OF_MONTH);
                button.setOnClickListener(v -> {
                    selected.set(targetYear, targetMonth, targetDay);
                    render();
                });
                cell.add(Calendar.DAY_OF_MONTH, 1);
            }
        }
    }

    /** 收集符合当前筛选条件的所有记录日期键（YYYYMMDD）。 */
    private Set<Integer> collectMarkedDays(List<RecordItem> allItems) {
        Set<Integer> keys = new HashSet<>();
        Calendar cursor = Calendar.getInstance();
        for (RecordItem item : allItems) {
            if (!matchesFilter(item)) {
                continue;
            }
            cursor.setTimeInMillis(item.timestamp);
            keys.add(dayKey(cursor));
        }
        return keys;
    }

    private boolean matchesFilter(RecordItem item) {
        return switch (filter) {
            case ALL -> true;
            case NOTES -> item.kind == RecordItem.Kind.NOTE;
            case NFC -> item.kind == RecordItem.Kind.NFC_READ || item.kind == RecordItem.Kind.NFC_WRITE;
        };
    }

    private long selectedDateWithCurrentTime() {
        Calendar now = Calendar.getInstance();
        Calendar target = (Calendar) selected.clone();
        target.set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY));
        target.set(Calendar.MINUTE, now.get(Calendar.MINUTE));
        target.set(Calendar.SECOND, now.get(Calendar.SECOND));
        target.set(Calendar.MILLISECOND, 0);
        return target.getTimeInMillis();
    }

    private static Calendar startOfDay(Calendar source) {
        Calendar copy = (Calendar) source.clone();
        copy.set(Calendar.HOUR_OF_DAY, 0);
        copy.set(Calendar.MINUTE, 0);
        copy.set(Calendar.SECOND, 0);
        copy.set(Calendar.MILLISECOND, 0);
        return copy;
    }

    private static int dayKey(Calendar date) {
        return date.get(Calendar.YEAR) * 10000
                + (date.get(Calendar.MONTH) + 1) * 100
                + date.get(Calendar.DAY_OF_MONTH);
    }
}
