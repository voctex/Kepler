package com.voctex.feature.examples.gallery.view;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.snackbar.Snackbar;
import com.voctex.R;
import com.voctex.core.ui.DemoActivity;
import com.voctex.databinding.ActivityCollapsingToolbarBinding;
import com.voctex.databinding.ItemCollapsingSectionBinding;

/** 折叠工具栏示例：展示视差头图、渐变遮罩、吸顶标题过渡、实时折叠进度与悬浮回顶联动。 */
public class CollapsingToolbarActivity extends DemoActivity {
    private ActivityCollapsingToolbarBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);

        binding = ActivityCollapsingToolbarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        initView();
    }

    private void initView() {
        setSupportActionBar(binding.collapsingToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.collapsingToolbar.setNavigationOnClickListener(v -> finish());
        binding.collapsingToolbarLayout.setTitle(getString(R.string.category_collapse));
        applyBottomSystemBarInsets();

        bindSection(binding.collapsingSec1, R.string.collapsing_sec1_tag,
                R.string.collapsing_sec1_title, R.string.collapsing_sec1_body,
                R.color.category_daily_bg, R.color.category_daily_tint);
        bindSection(binding.collapsingSec2, R.string.collapsing_sec2_tag,
                R.string.collapsing_sec2_title, R.string.collapsing_sec2_body,
                R.color.category_ui_bg, R.color.category_ui_tint);
        bindSection(binding.collapsingSec3, R.string.collapsing_sec3_tag,
                R.string.collapsing_sec3_title, R.string.collapsing_sec3_body,
                R.color.category_motion_bg, R.color.category_motion_tint);
        bindSection(binding.collapsingSec4, R.string.collapsing_sec4_tag,
                R.string.collapsing_sec4_title, R.string.collapsing_sec4_body,
                R.color.category_daily_bg, R.color.category_daily_tint);

        binding.collapsingAppbar.addOnOffsetChangedListener((appBarLayout, verticalOffset) -> {
            int range = appBarLayout.getTotalScrollRange();
            int percent = range <= 0 ? 0 : Math.min(100, Math.round(Math.abs(verticalOffset) * 100f / range));
            binding.collapsingStatePercent.setText(percent + "%");
            if (percent == 0) {
                binding.collapsingStateLabel.setText(R.string.collapsing_state_expanded);
            } else if (percent >= 98) {
                binding.collapsingStateLabel.setText(R.string.collapsing_state_collapsed);
            } else {
                binding.collapsingStateLabel.setText(getString(R.string.collapsing_state_scrolling, percent));
            }
        });

        binding.collapsingFab.setOnClickListener(this::scrollToTop);
    }

    private void bindSection(ItemCollapsingSectionBinding card, @StringRes int tag,
                             @StringRes int title, @StringRes int body,
                             @ColorRes int bgRes, @ColorRes int tintRes) {
        int bgColor = ContextCompat.getColor(this, bgRes);
        int tintColor = ContextCompat.getColor(this, tintRes);
        TextView tagView = card.sectionTag;
        tagView.setText(tag);
        tagView.setTextColor(tintColor);
        ViewCompat.setBackgroundTintList(tagView, ColorStateList.valueOf(bgColor));
        card.sectionTitle.setText(title);
        card.sectionBody.setText(body);
    }

    /** 为滚动正文与悬浮按钮补充底部系统栏内边距/外边距，避免被手势导航条遮挡。 */
    private void applyBottomSystemBarInsets() {
        final int baseBottomPadding = binding.collapsingNestedscrollview.getPaddingBottom();
        final int baseFabMargin = ((ViewGroup.MarginLayoutParams) binding.collapsingFab.getLayoutParams()).bottomMargin;
        ViewCompat.setOnApplyWindowInsetsListener(binding.collapsingNestedscrollview, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPaddingRelative(
                    view.getPaddingStart(),
                    view.getPaddingTop(),
                    view.getPaddingEnd(),
                    baseBottomPadding + bars.bottom
            );
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) binding.collapsingFab.getLayoutParams();
            lp.bottomMargin = baseFabMargin + bars.bottom;
            binding.collapsingFab.setLayoutParams(lp);
            return insets;
        });
    }

    /** 平滑滚回顶部并展开折叠头图，同时给出轻提示反馈。 */
    private void scrollToTop(View anchor) {
        binding.collapsingNestedscrollview.smoothScrollTo(0, 0);
        binding.collapsingAppbar.setExpanded(true, true);
        Snackbar.make(anchor, R.string.collapsing_scroll_top, Snackbar.LENGTH_SHORT).show();
    }
}
