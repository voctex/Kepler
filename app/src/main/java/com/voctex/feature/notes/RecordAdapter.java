package com.voctex.feature.notes;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.voctex.R;
import com.voctex.feature.notes.RecordsViewModel.RecordItem;

import java.text.DateFormat;
import java.util.Date;

/** 渲染「记录」页的统一时间轴卡片，区分备忘录与 NFC 读写记录样式。 */
final class RecordAdapter extends ArrayAdapter<RecordItem> {
    private final DateFormat timeFormat = DateFormat.getTimeInstance(DateFormat.SHORT);

    RecordAdapter(Context context) {
        super(context, 0);
    }

    @NonNull
    @Override
    public View getView(int position, View recycled, @NonNull ViewGroup parent) {
        View row = recycled != null ? recycled
                : LayoutInflater.from(getContext()).inflate(R.layout.item_record, parent, false);
        RecordItem item = getItem(position);
        if (item == null) {
            return row;
        }
        TextView badge = row.findViewById(R.id.record_badge);
        TextView time = row.findViewById(R.id.record_time);
        TextView title = row.findViewById(R.id.record_title);
        TextView preview = row.findViewById(R.id.record_preview);

        int badgeLabel;
        int bgRes;
        int tintRes;
        switch (item.kind) {
            case NOTE -> {
                badgeLabel = R.string.records_badge_note;
                bgRes = R.color.category_daily_bg;
                tintRes = R.color.category_daily_tint;
            }
            case NFC_READ -> {
                badgeLabel = R.string.records_badge_nfc_read;
                bgRes = R.color.category_ui_bg;
                tintRes = R.color.category_ui_tint;
            }
            case NFC_WRITE -> {
                badgeLabel = R.string.records_badge_nfc_write;
                bgRes = R.color.category_motion_bg;
                tintRes = R.color.category_motion_tint;
            }
            default -> throw new IllegalStateException("Unexpected record kind: " + item.kind);
        }

        badge.setText(badgeLabel);
        badge.setTextColor(ContextCompat.getColor(getContext(), tintRes));
        ViewCompat.setBackgroundTintList(badge,
                ColorStateList.valueOf(ContextCompat.getColor(getContext(), bgRes)));
        time.setText(timeFormat.format(new Date(item.timestamp)));

        if (item.kind == RecordItem.Kind.NOTE) {
            title.setText(item.title.isEmpty() ? getContext().getString(R.string.notes_untitled) : item.title);
            title.setMaxLines(1);
            String body = item.preview.trim();
            preview.setText(body);
            preview.setVisibility(body.isEmpty() ? View.GONE : View.VISIBLE);
        } else {
            String nfcPreview = item.preview.trim();
            title.setText(nfcPreview.isEmpty() ? getContext().getString(badgeLabel) : nfcPreview);
            title.setMaxLines(2);
            preview.setText("");
            preview.setVisibility(View.GONE);
        }
        return row;
    }
}
