package com.voctex.feature.history;

import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.voctex.R;
import com.voctex.data.history.HistoryEvent;
import com.voctex.data.history.HistoryEvent.Category;
import com.voctex.databinding.ActivityHistoryTodayBinding;
import com.voctex.feature.history.HistoryTodayViewModel.UiState;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** 历史上的今天：按日期浏览历史事件、人物诞辰与逝世，支持日期切换、分类筛选、复制与收藏至备忘录。 */
public final class HistoryTodayActivity extends AppCompatActivity {
    private static final String STATE_DATE = "date";
    private static final String STATE_FILTER = "filter";

    private enum Filter {
        ALL(R.id.history_filter_all),
        EVENT(R.id.history_filter_events),
        BIRTH(R.id.history_filter_births),
        DEATH(R.id.history_filter_deaths);

        final int viewId;

        Filter(int viewId) {
            this.viewId = viewId;
        }
    }

    private final Calendar selected = Calendar.getInstance();
    private ActivityHistoryTodayBinding binding;
    private HistoryTodayViewModel model;
    private HistoryEventAdapter adapter;
    private Filter filter = Filter.ALL;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        binding = ActivityHistoryTodayBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (state != null) {
            selected.setTimeInMillis(state.getLong(STATE_DATE, System.currentTimeMillis()));
            filter = Filter.valueOf(state.getString(STATE_FILTER, Filter.ALL.name()));
        } else {
            selected.setTimeInMillis(System.currentTimeMillis());
        }

        model = new ViewModelProvider(this, new ViewModelProvider.AndroidViewModelFactory(getApplication()))
                .get(HistoryTodayViewModel.class);
        adapter = new HistoryEventAdapter(this::showEventDetail);
        binding.historyList.setLayoutManager(new LinearLayoutManager(this));
        binding.historyList.setAdapter(adapter);

        binding.historyRefresh.setOnClickListener(v -> loadSelectedDate(true));
        binding.historyPrevDay.setOnClickListener(v -> shiftDay(-1));
        binding.historyNextDay.setOnClickListener(v -> shiftDay(1));
        binding.historyTodayBtn.setOnClickListener(v -> {
            selected.setTimeInMillis(System.currentTimeMillis());
            loadSelectedDate(false);
        });
        binding.historyDate.setOnClickListener(v -> pickDate());

        for (Filter option : Filter.values()) {
            findViewById(option.viewId).setOnClickListener(v -> {
                filter = option;
                renderState(model.state.getValue());
            });
        }

        model.state.observe(this, this::renderState);
        model.noteSaved.observe(this, saved -> {
            if (saved == null) {
                return;
            }
            model.consumeNoteSaved();
            Toast.makeText(this, saved ? R.string.history_saved_note : R.string.notes_error,
                    Toast.LENGTH_SHORT).show();
        });

        renderDateHeader();
        loadSelectedDate(false);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong(STATE_DATE, selected.getTimeInMillis());
        out.putString(STATE_FILTER, filter.name());
    }

    private void shiftDay(int delta) {
        selected.add(Calendar.DAY_OF_MONTH, delta);
        loadSelectedDate(false);
    }

    private void pickDate() {
        new DatePickerDialog(this, (picker, year, month, dayOfMonth) -> {
            selected.set(year, month, dayOfMonth);
            loadSelectedDate(false);
        }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH),
                selected.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void loadSelectedDate(boolean forceRefresh) {
        renderDateHeader();
        int month = selected.get(Calendar.MONTH) + 1;
        int day = selected.get(Calendar.DAY_OF_MONTH);
        model.load(month, day, forceRefresh);
    }

    private void renderDateHeader() {
        String pattern = android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "MMMd");
        binding.historyDate.setText(new SimpleDateFormat(pattern, Locale.getDefault()).format(selected.getTime()));
    }

    private void renderState(@Nullable UiState state) {
        for (Filter option : Filter.values()) {
            findViewById(option.viewId).setSelected(option == filter);
        }
        if (state == null) {
            return;
        }
        binding.historyLoading.setVisibility(state.loading ? View.VISIBLE : View.GONE);
        binding.historyRefresh.setEnabled(!state.loading);

        List<HistoryEvent> filtered = filterEvents(state.events);
        adapter.submit(filtered);

        boolean empty = filtered.isEmpty();
        binding.historyList.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.historyEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);

        int total = state.events.size();
        if (state.loading) {
            binding.historyStatus.setText(R.string.history_source_loading);
        } else {
            binding.historyStatus.setText(switch (state.source) {
                case ONLINE -> getString(R.string.history_source_online, total);
                case CACHED -> getString(R.string.history_source_cached, total);
                case BUILTIN_EXACT -> getString(R.string.history_source_builtin, total);
                case BUILTIN_MONTH -> getString(R.string.history_source_builtin_month, total);
            });
        }
    }

    @NonNull
    private List<HistoryEvent> filterEvents(@NonNull List<HistoryEvent> events) {
        if (filter == Filter.ALL) {
            return events;
        }
        Category target = switch (filter) {
            case EVENT -> Category.EVENT;
            case BIRTH -> Category.BIRTH;
            case DEATH -> Category.DEATH;
            default -> null;
        };
        if (target == null) {
            return events;
        }
        List<HistoryEvent> out = new ArrayList<>();
        for (HistoryEvent event : events) {
            if (event.category == target) {
                out.add(event);
            }
        }
        return Collections.unmodifiableList(out);
    }

    /** 展示单条历史事迹完整详情，支持一键复制和一键收藏到备忘录。 */
    private void showEventDetail(@NonNull HistoryEvent event) {
        String dateText = binding.historyDate.getText().toString();
        String yearText = HistoryEventAdapter.formatYear(this, event.year);
        String header = yearText + " · " + dateText;
        String detailBody = event.title + (event.summary.equals(event.title) ? "" : "\n\n" + event.summary);
        String copyContent = header + "\n" + detailBody;

        new AlertDialog.Builder(this)
                .setTitle(header)
                .setMessage(detailBody)
                .setPositiveButton(R.string.history_close, null)
                .setNeutralButton(R.string.history_copy, (dialog, which) -> copyText(header, copyContent))
                .setNegativeButton(R.string.history_save_note, (dialog, which) ->
                        model.saveAsNote(yearText + " " + event.title, header + "\n" + event.summary))
                .show();
    }

    private void copyText(@NonNull String label, @NonNull String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text));
            Toast.makeText(this, R.string.history_copied, Toast.LENGTH_SHORT).show();
        }
    }
}
