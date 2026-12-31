package com.voctex.feature.history;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.voctex.R;
import com.voctex.data.history.HistoryEvent;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** 渲染「历史上的今天」时间轴事迹卡片，区分事件、诞辰与逝世配色并展示距今年数。 */
final class HistoryEventAdapter extends RecyclerView.Adapter<HistoryEventAdapter.Holder> {
    interface OnEventClickListener {
        void onEventClick(@NonNull HistoryEvent event);
    }

    private final List<HistoryEvent> items = new ArrayList<>();
    private final int currentYear = Calendar.getInstance().get(Calendar.YEAR);
    private final OnEventClickListener listener;

    HistoryEventAdapter(@NonNull OnEventClickListener listener) {
        this.listener = listener;
    }

    void submit(@NonNull List<HistoryEvent> events) {
        items.clear();
        items.addAll(events);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history_event, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        HistoryEvent event = items.get(position);
        Context context = holder.itemView.getContext();

        int bgRes;
        int tintRes;
        int badgeTextRes;
        switch (event.category) {
            case BIRTH -> {
                bgRes = R.color.category_ui_bg;
                tintRes = R.color.category_ui_tint;
                badgeTextRes = R.string.history_badge_birth;
            }
            case DEATH -> {
                bgRes = R.color.category_motion_bg;
                tintRes = R.color.category_motion_tint;
                badgeTextRes = R.string.history_badge_death;
            }
            default -> {
                bgRes = R.color.category_daily_bg;
                tintRes = R.color.category_daily_tint;
                badgeTextRes = R.string.history_badge_event;
            }
        }

        int bgColor = ContextCompat.getColor(context, bgRes);
        int tintColor = ContextCompat.getColor(context, tintRes);

        holder.year.setText(formatYear(context, event.year));
        holder.year.setTextColor(tintColor);
        ViewCompat.setBackgroundTintList(holder.year, ColorStateList.valueOf(bgColor));

        holder.category.setText(badgeTextRes);
        holder.category.setTextColor(tintColor);

        int ago = event.yearsAgo(currentYear);
        holder.ago.setText(ago == 0
                ? context.getString(R.string.history_this_year)
                : context.getString(R.string.history_years_ago, ago));

        holder.title.setText(event.title);
        boolean sameAsTitle = event.summary.isEmpty() || event.summary.equals(event.title);
        holder.summary.setText(event.summary);
        holder.summary.setVisibility(sameAsTitle ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> listener.onEventClick(event));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    static String formatYear(@NonNull Context context, int year) {
        if (year < 0) {
            return context.getString(R.string.history_year_bc, Math.abs(year));
        }
        return context.getString(R.string.history_year_ad, year);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView year;
        final TextView category;
        final TextView ago;
        final TextView title;
        final TextView summary;

        Holder(@NonNull View itemView) {
            super(itemView);
            year = itemView.findViewById(R.id.history_item_year);
            category = itemView.findViewById(R.id.history_item_category);
            ago = itemView.findViewById(R.id.history_item_ago);
            title = itemView.findViewById(R.id.history_item_title);
            summary = itemView.findViewById(R.id.history_item_summary);
        }
    }
}
