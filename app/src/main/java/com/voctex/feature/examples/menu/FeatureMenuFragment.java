package com.voctex.feature.examples.menu;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.voctex.R;
import com.voctex.app.KeplerApplication;
import com.voctex.banner.BannerLayout;
import com.voctex.banner.BannerTransition;
import com.voctex.banner.interfac.IBannerEntity;
import com.voctex.core.ui.DemoFragment;
import com.voctex.core.util.ToastUtils;
import com.voctex.feature.examples.animation.LoadingDemoActivity;
import com.voctex.feature.examples.animation.RotationDemoActivity;
import com.voctex.feature.examples.gallery.view.CollapsingToolbarActivity;
import com.voctex.feature.examples.gallery.view.LayoutGalleryActivity;
import com.voctex.feature.examples.rx.RxJavaActivity;
import com.voctex.feature.examples.tabs.SlidingTabsActivity;

import java.util.ArrayList;
import java.util.List;

/** 在「更多功能」中展示基于 Banner 2.1.0 的图片轮播（支持多切换动效与自定义指示器）及功能菜单。 */
public class FeatureMenuFragment extends DemoFragment {
    private static final String STATE_TRANSITION = "banner_transition";
    private static final String STATE_INDICATOR = "banner_indicator";
    private static final String STATE_INDICATOR_VISIBLE = "banner_indicator_visible";

    private static final int[] IMAGES = {R.mipmap.pic_one, R.mipmap.pic_two,
            R.mipmap.pic_three, R.mipmap.pic_four, R.mipmap.pic_five};

    private enum IndicatorStyle {
        CAPSULE, BADGE, DOTS
    }

    private BannerLayout banner;
    private CapsuleBannerIndicator capsuleIndicator;
    private BadgeBannerIndicator badgeIndicator;
    private TextView statusBadge;
    private Button indicatorToggle;

    private BannerTransition transition = BannerTransition.DEPTH;
    private IndicatorStyle indicatorStyle = IndicatorStyle.CAPSULE;
    private boolean indicatorVisible = true;
    private int currentPage;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            BannerTransition[] transitions = BannerTransition.values();
            int tIndex = savedInstanceState.getInt(STATE_TRANSITION, BannerTransition.DEPTH.ordinal());
            transition = tIndex >= 0 && tIndex < transitions.length ? transitions[tIndex] : BannerTransition.DEPTH;

            IndicatorStyle[] styles = IndicatorStyle.values();
            int sIndex = savedInstanceState.getInt(STATE_INDICATOR, IndicatorStyle.CAPSULE.ordinal());
            indicatorStyle = sIndex >= 0 && sIndex < styles.length ? styles[sIndex] : IndicatorStyle.CAPSULE;

            indicatorVisible = savedInstanceState.getBoolean(STATE_INDICATOR_VISIBLE, true);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putInt(STATE_TRANSITION, transition.ordinal());
        outState.putInt(STATE_INDICATOR, indicatorStyle.ordinal());
        outState.putBoolean(STATE_INDICATOR_VISIBLE, indicatorVisible);
        super.onSaveInstanceState(outState);
    }

    /** 返回包含轮播、2.1 效果面板和菜单的可滚动布局。 */
    @Override
    protected int getLayout() {
        return R.layout.fragment_feature_menu;
    }

    /** 绑定 Banner 2.1.0 本地图片、切换动画、自定义指示器及菜单点击事件。 */
    @Override
    protected void initView() {
        List<IBannerEntity> images = new ArrayList<>();
        for (int image : IMAGES) {
            images.add(() -> "android.resource://" + mContext.getPackageName() + "/" + image);
        }
        banner = mViewGroup.findViewById(R.id.first_banner);
        statusBadge = mViewGroup.findViewById(R.id.banner_status_badge);
        indicatorToggle = mViewGroup.findViewById(R.id.banner_indicator_toggle);

        capsuleIndicator = new CapsuleBannerIndicator(mContext);
        badgeIndicator = new BadgeBannerIndicator(mContext);
        currentPage = 0;

        banner.setEntities(images, (url, view) -> Glide.with(this).load(url).centerCrop().into(view));
        banner.setOnBannerClickListener((position, item) -> ToastUtils.s(mContext,
                getString(R.string.feature_slide_number, position + 1, IMAGES.length)));
        banner.setSlidingPageListener(index -> {
            currentPage = index;
            renderStatusBadge();
        });

        bindBannerControls();
        applyTransition();
        applyIndicator();
        renderControlStates();

        RecyclerView menu = mViewGroup.findViewById(R.id.first_recyclerview);
        menu.setLayoutManager(new LinearLayoutManager(mContext));
        List<FeatureMenuItem> items = new ArrayList<>();
        for (String title : getResources().getStringArray(R.array.first_recycler_list)) {
            FeatureMenuItem item = new FeatureMenuItem();
            item.setTitle(title);
            items.add(item);
        }
        FeatureMenuAdapter adapter = new FeatureMenuAdapter(menu, items);
        adapter.setOnItemClickListener((view, item, position) -> openFeature(position));
        menu.setAdapter(adapter);
    }

    private void bindBannerControls() {
        bindTransitionButton(R.id.banner_transition_depth, BannerTransition.DEPTH);
        bindTransitionButton(R.id.banner_transition_scale, BannerTransition.SCALE);
        bindTransitionButton(R.id.banner_transition_cube, BannerTransition.CUBE);
        bindTransitionButton(R.id.banner_transition_fade, BannerTransition.FADE);
        bindTransitionButton(R.id.banner_transition_zoom_out, BannerTransition.ZOOM_OUT);
        bindTransitionButton(R.id.banner_transition_default, BannerTransition.DEFAULT);

        bindIndicatorButton(R.id.banner_indicator_capsule, IndicatorStyle.CAPSULE);
        bindIndicatorButton(R.id.banner_indicator_badge, IndicatorStyle.BADGE);
        bindIndicatorButton(R.id.banner_indicator_dots, IndicatorStyle.DOTS);

        indicatorToggle.setOnClickListener(v -> {
            indicatorVisible = !indicatorVisible;
            banner.setIndicatorVisible(indicatorVisible);
            renderIndicatorToggle();
        });
    }

    private void bindTransitionButton(int id, BannerTransition target) {
        mViewGroup.findViewById(id).setOnClickListener(v -> {
            transition = target;
            applyTransition();
            renderControlStates();
        });
    }

    private void bindIndicatorButton(int id, IndicatorStyle target) {
        mViewGroup.findViewById(id).setOnClickListener(v -> {
            indicatorStyle = target;
            applyIndicator();
            renderControlStates();
        });
    }

    private void applyTransition() {
        banner.setPageTransition(transition);
    }

    private void applyIndicator() {
        int white = ContextCompat.getColor(mContext, R.color.white);
        switch (indicatorStyle) {
            case CAPSULE:
                FrameLayout.LayoutParams capsuleParams = new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
                );
                int margin = Math.round(12f * mContext.getResources().getDisplayMetrics().density);
                capsuleParams.setMargins(margin, margin, margin, margin);
                banner.setIndicator(capsuleIndicator, capsuleParams);
                banner.setPointColor(white, 0x80FFFFFF);
                break;
            case BADGE:
                banner.setIndicator(badgeIndicator, BadgeBannerIndicator.createCornerLayoutParams(mContext));
                banner.setPointColor(white, 0x80FFFFFF);
                break;
            case DOTS:
                banner.setIndicator(null);
                banner.setPointPotision(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                banner.setPointColor(white, ContextCompat.getColor(mContext, R.color.colorAccent));
                break;
        }
        banner.setIndicatorVisible(indicatorVisible);
    }

    private void renderControlStates() {
        styleChip(R.id.banner_transition_depth, transition == BannerTransition.DEPTH);
        styleChip(R.id.banner_transition_scale, transition == BannerTransition.SCALE);
        styleChip(R.id.banner_transition_cube, transition == BannerTransition.CUBE);
        styleChip(R.id.banner_transition_fade, transition == BannerTransition.FADE);
        styleChip(R.id.banner_transition_zoom_out, transition == BannerTransition.ZOOM_OUT);
        styleChip(R.id.banner_transition_default, transition == BannerTransition.DEFAULT);

        styleChip(R.id.banner_indicator_capsule, indicatorStyle == IndicatorStyle.CAPSULE);
        styleChip(R.id.banner_indicator_badge, indicatorStyle == IndicatorStyle.BADGE);
        styleChip(R.id.banner_indicator_dots, indicatorStyle == IndicatorStyle.DOTS);

        renderIndicatorToggle();
        renderStatusBadge();
    }

    private void renderIndicatorToggle() {
        if (indicatorToggle != null) {
            indicatorToggle.setText(indicatorVisible
                    ? R.string.banner_indicator_hide : R.string.banner_indicator_show);
        }
    }

    private void renderStatusBadge() {
        if (statusBadge == null || !isAdded()) {
            return;
        }
        statusBadge.setText(getString(R.string.banner_panel_status,
                currentPage + 1, IMAGES.length, getString(transitionLabel(transition))));
    }

    private void styleChip(int buttonId, boolean selected) {
        Button button = mViewGroup.findViewById(buttonId);
        button.setSelected(selected);
        button.setTextColor(ContextCompat.getColor(mContext,
                selected ? R.color.home_active : R.color.notes_ink));
    }

    @StringRes
    private static int transitionLabel(BannerTransition transition) {
        return switch (transition) {
            case DEFAULT -> R.string.banner_transition_default;
            case FADE -> R.string.banner_transition_fade;
            case DEPTH -> R.string.banner_transition_depth;
            case ZOOM_OUT -> R.string.banner_transition_zoom_out;
            case SCALE -> R.string.banner_transition_scale;
            case CUBE -> R.string.banner_transition_cube;
        };
    }

    /** 交由 Banner 处理触摸和窗口可见性，首屏停留 2 秒，后续每页停留 4.5 秒。 */
    @Override
    public void onResume() {
        super.onResume();
        banner.schedule(2000, 4500);
    }

    /** 页面失去交互时撤销轮播计时，返回时重新开始。 */
    @Override
    public void onPause() {
        banner.stop();
        super.onPause();
    }

    /** 页面销毁后不再持有轮播与面板视图。 */
    @Override
    public void onDestroyView() {
        banner = null;
        capsuleIndicator = null;
        badgeIndicator = null;
        statusBadge = null;
        indicatorToggle = null;
        super.onDestroyView();
    }

    /** 按 first_recycler_list 中的位置切换主题或打开示例页。 */
    private void openFeature(int position) {
        if (position == 0) {
            KeplerApplication.toggleTheme(requireContext());
            return;
        }
        Class<?> destination = switch (position) {
            case 1 -> SlidingTabsActivity.class;
            case 2 -> LoadingDemoActivity.class;
            case 3 -> LayoutGalleryActivity.class;
            case 4 -> CollapsingToolbarActivity.class;
            case 5 -> RotationDemoActivity.class;
            case 6 -> RxJavaActivity.class;
            default -> throw new IndexOutOfBoundsException("Feature " + position);
        };
        startActivity(new Intent(requireContext(), destination));
    }
}
