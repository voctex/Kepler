package com.voctex.feature.categories;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;

import com.voctex.R;
import com.voctex.codetools.CodeToolsActivity;
import com.voctex.core.ui.HomeNavigation;
import com.voctex.feature.currency.CurrencyActivity;
import com.voctex.feature.examples.animation.LoadingDemoActivity;
import com.voctex.feature.examples.animation.RotationDemoActivity;
import com.voctex.feature.examples.animation.WaveArcDemoActivity;
import com.voctex.feature.examples.gallery.view.CollapsingToolbarActivity;
import com.voctex.feature.examples.gallery.view.LayoutGalleryActivity;
import com.voctex.feature.examples.nfc.NfcReaderActivity;
import com.voctex.feature.examples.tabs.SlidingTabsActivity;
import com.voctex.feature.history.HistoryTodayActivity;
import com.voctex.feature.notes.NotesActivity;
import com.voctex.feature.radix.RadixConverterActivity;

import java.util.Locale;

/** 分类页按用途组织全站工具和示例，支持关键词搜索、暗黑模式自适应配色与本机收藏。 */
public class CategoriesFragment extends Fragment {
    private static final String STATE_GROUP = "group";
    private static final String STATE_QUERY = "query";

    private enum Group {
        ALL(R.id.category_all, R.string.category_all, 0, 0),
        SAVED(R.id.category_saved, R.string.category_saved, 0, 0),
        DAILY(R.id.category_daily, R.string.category_daily,
                R.color.category_daily_bg, R.color.category_daily_tint),
        UI(R.id.category_ui, R.string.category_ui,
                R.color.category_ui_bg, R.color.category_ui_tint),
        MOTION(R.id.category_motion, R.string.category_motion,
                R.color.category_motion_bg, R.color.category_motion_tint);

        final int filter;
        @StringRes final int label;
        @ColorRes final int background;
        @ColorRes final int tint;

        Group(int filter, @StringRes int label, @ColorRes int background, @ColorRes int tint) {
            this.filter = filter;
            this.label = label;
            this.background = background;
            this.tint = tint;
        }
    }

    private enum Entry {
        NOTES(Group.DAILY, R.string.notes, R.string.category_notes_hint,
                R.drawable.profile_notes, NotesActivity.class),
        CALENDAR(Group.DAILY, R.string.main_tab2, R.string.category_calendar_hint,
                R.drawable.ic_home_calendar, null),
        CURRENCY(Group.DAILY, R.string.currency_title, R.string.category_currency_hint,
                R.drawable.category_currency, CurrencyActivity.class),
        CODES(Group.DAILY, com.voctex.codetools.R.string.codes_title, R.string.category_codes_hint,
                R.drawable.category_codes, CodeToolsActivity.class),
        NFC(Group.DAILY, R.string.nfc_title, R.string.category_nfc_hint,
                R.drawable.category_nfc, NfcReaderActivity.class),
        RADIX(Group.DAILY, R.string.radix_title, R.string.category_radix_hint,
                R.drawable.category_radix, RadixConverterActivity.class),
        HISTORY(Group.DAILY, R.string.history_title, R.string.category_history_hint,
                R.drawable.category_history, HistoryTodayActivity.class),
        TABS(Group.UI, R.string.category_tabs, R.string.category_tabs_hint,
                R.drawable.category_tabs, SlidingTabsActivity.class),
        LAYOUTS(Group.UI, R.string.category_toolbar, R.string.category_toolbar_hint,
                R.drawable.ic_home_grid, LayoutGalleryActivity.class),
        COLLAPSE(Group.UI, R.string.category_collapse, R.string.category_collapse_hint,
                R.drawable.category_collapse, CollapsingToolbarActivity.class),
        WAVE(Group.MOTION, R.string.category_wave, R.string.category_wave_hint,
                R.drawable.category_wave, WaveArcDemoActivity.class),
        LOADING(Group.MOTION, R.string.category_loading, R.string.category_loading_hint,
                R.drawable.category_loading, LoadingDemoActivity.class),
        ROTATION(Group.MOTION, R.string.feature_animation, R.string.category_rotation_hint,
                R.drawable.category_rotation, RotationDemoActivity.class);

        final Group group;
        final int title, hint, icon;
        final Class<? extends android.app.Activity> destination;

        Entry(Group group, int title, int hint, int icon, Class<? extends android.app.Activity> destination) {
            this.group = group;
            this.title = title;
            this.hint = hint;
            this.icon = icon;
            this.destination = destination;
        }
    }

    private Group selected = Group.ALL;
    private String query = "";
    private SharedPreferences favorites;

    /** 使用分类目录布局，首页预加载时不创建动画控件。 */
    public CategoriesFragment() {
        super(R.layout.fragment_categories);
    }

    /** 恢复筛选与搜索状态，绑定搜索框、分类按钮及空状态返回入口。 */
    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        favorites = requireContext().getSharedPreferences("category_favorites", Context.MODE_PRIVATE);
        if (state != null) {
            selected = Group.valueOf(state.getString(STATE_GROUP, Group.ALL.name()));
            query = state.getString(STATE_QUERY, "");
        }
        EditText search = view.findViewById(R.id.category_search);
        View clear = view.findViewById(R.id.category_search_clear);
        if (!query.isEmpty()) {
            search.setText(query);
            search.setSelection(query.length());
        }
        clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
        clear.setOnClickListener(v -> search.setText(""));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString();
                clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                render(view);
            }
        });
        for (Group group : Group.values()) {
            view.findViewById(group.filter).setOnClickListener(v -> select(group));
        }
        view.findViewById(R.id.category_browse).setOnClickListener(v -> {
            if (!query.isEmpty()) {
                search.setText("");
            }
            view.findViewById(R.id.category_scroll).scrollTo(0, 0);
            select(Group.ALL);
        });
        render(view);
    }

    /** 在屏幕旋转或系统重建后保留当前筛选分组和搜索关键词。 */
    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(STATE_GROUP, selected.name());
        out.putString(STATE_QUERY, query);
    }

    /** 切换分组并将新结果滚动到顶部。 */
    private void select(Group group) {
        selected = group;
        render(requireView());
        requireView().findViewById(R.id.category_results).scrollTo(0, 0);
    }

    /** 按可用宽度排列等宽卡片，组合分组筛选与搜索条件并适配日夜间配色。 */
    private void render(View root) {
        for (Group group : Group.values()) {
            root.findViewById(group.filter).setSelected(group == selected);
        }
        LinearLayout grid = root.findViewById(R.id.category_grid);
        grid.removeAllViews();
        var config = getResources().getConfiguration();
        int columns = Math.max(1, Math.min(4, (int) ((config.screenWidthDp - 22) / (145 * config.fontScale))));
        String keyword = query.trim().toLowerCase(Locale.getDefault());
        LinearLayout row = null;
        int count = 0;
        for (Entry entry : Entry.values()) {
            boolean saved = favorites.getBoolean(entry.name(), false);
            if (selected != Group.ALL && selected != entry.group && !(selected == Group.SAVED && saved)) {
                continue;
            }
            if (!keyword.isEmpty() && !matches(entry, keyword)) {
                continue;
            }
            if (count++ % columns == 0) {
                row = new LinearLayout(requireContext());
                row.setWeightSum(columns);
                row.setBaselineAligned(false);
                grid.addView(row, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            }
            View card = getLayoutInflater().inflate(R.layout.item_category, row, false);
            row.addView(card);
            int bgColor = ContextCompat.getColor(requireContext(), entry.group.background);
            int tintColor = ContextCompat.getColor(requireContext(), entry.group.tint);

            ImageView icon = card.findViewById(R.id.category_icon);
            icon.setImageResource(entry.icon);
            icon.setColorFilter(tintColor);
            ViewCompat.setBackgroundTintList(icon, ColorStateList.valueOf(bgColor));

            ((TextView) card.findViewById(R.id.category_title)).setText(entry.title);
            ((TextView) card.findViewById(R.id.category_hint)).setText(entry.hint);

            TextView badge = card.findViewById(R.id.category_badge);
            badge.setText(entry.group.label);
            badge.setTextColor(tintColor);
            ViewCompat.setBackgroundTintList(badge, ColorStateList.valueOf(bgColor));

            card.setOnClickListener(v -> open(entry));
            bindStar(card.findViewById(R.id.category_star), entry, saved);
        }
        ((TextView) root.findViewById(R.id.category_count)).setText(getString(R.string.category_count, count));
        root.findViewById(R.id.category_results).setVisibility(count == 0 ? View.GONE : View.VISIBLE);
        View empty = root.findViewById(R.id.category_empty);
        empty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        if (count == 0) {
            boolean searching = !keyword.isEmpty();
            ImageView emptyIcon = root.findViewById(R.id.category_empty_icon);
            emptyIcon.setImageResource(searching ? R.drawable.category_search : R.drawable.category_star_on);
            emptyIcon.setColorFilter(searching
                    ? ContextCompat.getColor(requireContext(), R.color.home_muted) : 0xFFFFB65C);
            ((TextView) root.findViewById(R.id.category_empty_title))
                    .setText(searching ? R.string.category_search_empty : R.string.category_empty);
            ((TextView) root.findViewById(R.id.category_empty_hint))
                    .setText(searching ? R.string.category_search_empty_hint : R.string.category_hint);
        }
    }

    /** 匹配功能标题、简介和所属分组名称。 */
    private boolean matches(Entry entry, String keyword) {
        Locale locale = Locale.getDefault();
        return getString(entry.title).toLowerCase(locale).contains(keyword)
                || getString(entry.hint).toLowerCase(locale).contains(keyword)
                || getString(entry.group.label).toLowerCase(locale).contains(keyword);
    }

    /** 更新星标和无障碍说明，仅在收藏分组移除条目时重排卡片。 */
    private void bindStar(ImageButton star, Entry entry, boolean saved) {
        star.setImageResource(saved ? R.drawable.category_star_on : R.drawable.category_star);
        star.setColorFilter(saved ? 0xFFE39623 : ContextCompat.getColor(requireContext(), R.color.home_muted));
        star.setContentDescription(getString(saved ? R.string.category_remove : R.string.category_add,
                getString(entry.title)));
        star.setOnClickListener(v -> {
            favorites.edit().putBoolean(entry.name(), !saved).apply();
            if (selected == Group.SAVED) render(requireView());
            else bindStar(star, entry, !saved);
        });
    }

    /** 打开对应功能，记录页通过宿主导航，其余进入独立工具或示例页。 */
    private void open(Entry entry) {
        if (entry == Entry.CALENDAR) {
            HomeNavigation.openCalendar(this);
        } else {
            startActivity(new Intent(requireContext(), entry.destination));
        }
    }
}
