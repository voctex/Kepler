package com.voctex.feature.categories;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

import com.voctex.R;
import com.voctex.core.ui.HomeNavigation;
import com.voctex.core.widget.CircleWaveView;
import com.voctex.core.widget.ExpandingRingView;
import com.voctex.feature.currency.CurrencyActivity;
import com.voctex.feature.examples.animation.LoadingDemoActivity;
import com.voctex.feature.examples.animation.RotationDemoActivity;
import com.voctex.feature.examples.contacts.ContactsDemoActivity;
import com.voctex.feature.examples.gallery.view.CollapsingToolbarActivity;
import com.voctex.feature.examples.gallery.view.LayoutGalleryActivity;
import com.voctex.feature.examples.tabs.SlidingTabsActivity;
import com.voctex.feature.notes.NotesActivity;

/** 分类页按用途组织工具和示例，收藏以稳定的功能名称保存在本机。 */
public class CategoriesFragment extends Fragment {
    private enum Group {
        ALL(R.id.category_all, 0, 0), SAVED(R.id.category_saved, 0, 0),
        DAILY(R.id.category_daily, 0xFFD2F5F0, 0xFF006764),
        UI(R.id.category_ui, 0xFFDFE9FF, 0xFF3556A0),
        MOTION(R.id.category_motion, 0xFFFFEACD, 0xFF914806);

        final int filter, background, tint;

        /** 指定筛选按钮及该组图标的背景色、前景色。 */
        Group(int filter, int background, int tint) {
            this.filter = filter;
            this.background = background;
            this.tint = tint;
        }
    }

    private enum Entry {
        NOTES(Group.DAILY, R.string.notes, R.string.category_notes_hint, R.drawable.profile_notes, NotesActivity.class),
        CALENDAR(Group.DAILY, R.string.main_tab2, R.string.category_calendar_hint, R.drawable.ic_home_calendar, null),
        CURRENCY(Group.DAILY, R.string.currency_title, R.string.category_currency_hint, R.drawable.category_currency, CurrencyActivity.class),
        TABS(Group.UI, R.string.category_tabs, R.string.category_tabs_hint, R.drawable.category_tabs, SlidingTabsActivity.class),
        LAYOUTS(Group.UI, R.string.category_toolbar, R.string.category_toolbar_hint, R.drawable.ic_home_grid, LayoutGalleryActivity.class),
        COLLAPSE(Group.UI, R.string.category_collapse, R.string.category_collapse_hint, R.drawable.category_collapse, CollapsingToolbarActivity.class),
        CONTACTS(Group.UI, R.string.feature_contacts, R.string.category_contacts_hint, R.drawable.ic_home_profile, ContactsDemoActivity.class),
        WAVE(Group.MOTION, R.string.category_wave, R.string.category_wave_hint, R.drawable.category_wave, null),
        LOADING(Group.MOTION, R.string.category_loading, R.string.category_loading_hint, R.drawable.category_loading, LoadingDemoActivity.class),
        ROTATION(Group.MOTION, R.string.feature_animation, R.string.category_rotation_hint, R.drawable.category_rotation, RotationDemoActivity.class);

        final Group group;
        final int title, hint, icon;
        final Class<? extends android.app.Activity> destination;

        /** 定义卡片内容，日历和动效预览由当前页面处理。 */
        Entry(Group group, int title, int hint, int icon, Class<? extends android.app.Activity> destination) {
            this.group = group;
            this.title = title;
            this.hint = hint;
            this.icon = icon;
            this.destination = destination;
        }
    }

    private Group selected = Group.ALL;
    private SharedPreferences favorites;

    /** 使用分类目录布局，首页预加载时不创建动画控件。 */
    public CategoriesFragment() {
        super(R.layout.fragment_categories);
    }

    /** 恢复筛选状态，绑定各分类按钮及空收藏页的返回入口。 */
    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        favorites = requireContext().getSharedPreferences("category_favorites", Context.MODE_PRIVATE);
        if (state != null) selected = Group.valueOf(state.getString("group", Group.ALL.name()));
        for (Group group : Group.values()) {
            view.findViewById(group.filter).setOnClickListener(v -> select(group));
        }
        view.findViewById(R.id.category_browse).setOnClickListener(v -> {
            view.findViewById(R.id.category_scroll).scrollTo(0, 0);
            select(Group.ALL);
        });
        render(view);
    }

    /** 在屏幕旋转或系统重建后保留当前筛选。 */
    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("group", selected.name());
    }

    /** 切换分组并将新结果滚动到顶部。 */
    private void select(Group group) {
        selected = group;
        render(requireView());
        requireView().findViewById(R.id.category_results).scrollTo(0, 0);
    }

    /** 按可用宽度排列等宽卡片，保持最后一行的列宽并同步数量与空状态。 */
    private void render(View root) {
        for (Group group : Group.values()) {
            root.findViewById(group.filter).setSelected(group == selected);
        }
        LinearLayout grid = root.findViewById(R.id.category_grid);
        grid.removeAllViews();
        var config = getResources().getConfiguration();
        int columns = Math.max(1, Math.min(4, (int) ((config.screenWidthDp - 22) / (145 * config.fontScale))));
        LinearLayout row = null;
        int count = 0;
        for (Entry entry : Entry.values()) {
            boolean saved = favorites.getBoolean(entry.name(), false);
            if (selected != Group.ALL && selected != entry.group && !(selected == Group.SAVED && saved)) continue;
            if (count++ % columns == 0) {
                row = new LinearLayout(requireContext());
                row.setWeightSum(columns);
                row.setBaselineAligned(false);
                grid.addView(row, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            }
            View card = getLayoutInflater().inflate(R.layout.item_category, row, false);
            row.addView(card);
            ImageView icon = card.findViewById(R.id.category_icon);
            icon.setImageResource(entry.icon);
            icon.setColorFilter(entry.group.tint);
            androidx.core.view.ViewCompat.setBackgroundTintList(icon,
                    android.content.res.ColorStateList.valueOf(entry.group.background));
            ((TextView) card.findViewById(R.id.category_title)).setText(entry.title);
            ((TextView) card.findViewById(R.id.category_hint)).setText(entry.hint);
            card.setOnClickListener(v -> open(entry));
            bindStar(card.findViewById(R.id.category_star), entry, saved);
        }
        ((TextView) root.findViewById(R.id.category_count)).setText(getString(R.string.category_count, count));
        root.findViewById(R.id.category_results).setVisibility(count == 0 ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.category_empty).setVisibility(count == 0 ? View.VISIBLE : View.GONE);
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

    /** 打开对应功能，日历通过宿主导航，水波示例在弹窗中播放。 */
    private void open(Entry entry) {
        if (entry == Entry.CALENDAR) {
            HomeNavigation.openCalendar(this);
        } else if (entry == Entry.WAVE) {
            new WaveDialog().show(getChildFragmentManager(), "wave");
        } else {
            startActivity(new Intent(requireContext(), entry.destination));
        }
    }

    public static final class WaveDialog extends DialogFragment {
        /** 创建包含原有水波和圆弧控件的预览窗口。 */
        @NonNull
        @Override
        public Dialog onCreateDialog(Bundle state) {
            return new AlertDialog.Builder(requireContext()).setTitle(R.string.category_wave)
                    .setView(R.layout.dialog_category_wave).setPositiveButton(android.R.string.ok, null).create();
        }

        /** 窗口可见时启动圆弧动画，水波由窗口焦点驱动。 */
        @Override
        public void onStart() {
            super.onStart();
            requireDialog().<ExpandingRingView>findViewById(R.id.view6).setDuration(1, 25);
        }

        /** 关闭或退到后台时停止两个预览，避免持续刷新。 */
        @Override
        public void onStop() {
            requireDialog().<CircleWaveView>findViewById(R.id.view5).stop();
            requireDialog().<ExpandingRingView>findViewById(R.id.view6).cancel();
            super.onStop();
        }
    }
}
