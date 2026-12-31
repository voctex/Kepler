package com.voctex.feature.examples.menu;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.ViewPager;

import com.voctex.R;
import com.voctex.banner.BannerLayout;
import com.voctex.banner.BannerPointLayout;
import com.voctex.core.util.Preferences;
import com.voctex.feature.examples.animation.LoadingDemoActivity;
import com.voctex.feature.examples.animation.RotationDemoActivity;
import com.voctex.feature.examples.gallery.view.CollapsingToolbarActivity;
import com.voctex.feature.examples.gallery.view.LayoutGalleryActivity;
import com.voctex.feature.examples.rx.RxJavaActivity;
import com.voctex.feature.examples.tabs.SlidingTabsActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37})
public class MoreFeaturesTest {
    /** Verifies visible, paused and resumed playback through the public Banner 2.0 callback. */
    @Test
    public void moreFeaturesRestoresBannerAndRoutes() {
        try (var controller = Robolectric.buildActivity(MoreFeaturesActivity.class).setup()) {
            var main = shadowOf(Looper.getMainLooper());
            main.idle();
            BannerLayout banner = controller.get().findViewById(R.id.first_banner);
            List<Integer> selections = new ArrayList<>();
            banner.setSlidingPageListener(selections::add);
            banner.getRootView().dispatchWindowVisibilityChanged(View.VISIBLE);
            assertTrue(banner.isShown());
            main.idleFor(3, TimeUnit.SECONDS);
            assertEquals(Collections.singletonList(1), selections);
            // Robolectric advances the clock without drawing the final ViewPager animation frame.
            banner.onPageScrollStateChanged(ViewPager.SCROLL_STATE_IDLE);
            controller.pause();
            main.idleFor(6, TimeUnit.SECONDS);
            assertEquals(1, selections.size());
            controller.resume();
            main.idleFor(2100, TimeUnit.MILLISECONDS);
            assertEquals(java.util.Arrays.asList(1, 2), selections);
            controller.recreate();
            main.idle();
            var activity = controller.get();
            assertNotNull(activity.findViewById(R.id.first_banner));
            RecyclerView menu = activity.findViewById(R.id.first_recyclerview);
            Class<?>[] targets = {SlidingTabsActivity.class, LoadingDemoActivity.class, LayoutGalleryActivity.class,
                    CollapsingToolbarActivity.class, RotationDemoActivity.class,
                    RxJavaActivity.class};
            assertEquals(targets.length + 1, menu.getAdapter().getItemCount());
            for (int i = 0; i < targets.length; i++) {
                var row = menu.findViewHolderForAdapterPosition(i + 1);
                assertNotNull(row);
                assertTrue(row.itemView.performClick());
                var intent = shadowOf(activity).getNextStartedActivity();
                assertEquals(targets[i].getName(),
                        intent.resolveActivityInfo(activity.getPackageManager(), 0).name);
            }
            activity.onBackPressed();
            assertTrue(activity.isFinishing());
        }
    }

    /** 验证 Banner 2.1.0 切换动效、三款指示器（含跟手胶囊绘制）、显隐控制及重建恢复。 */
    @Test
    @Config(qualifiers = "zh-rCN-night")
    public void banner21SwitchesTransitionsIndicatorsAndPersistsState() {
        try (var controller = Robolectric.buildActivity(MoreFeaturesActivity.class).setup()) {
            shadowOf(Looper.getMainLooper()).idle();
            var activity = controller.get();
            BannerLayout banner = activity.findViewById(R.id.first_banner);
            TextView badge = activity.findViewById(R.id.banner_status_badge);

            // 默认使用景深层叠与跟手胶囊指示器
            assertNotNull(banner.getPageTransformer());
            assertTrue(banner.getIndicator() instanceof CapsuleBannerIndicator);
            assertEquals("1 / 5 · 景深层叠", badge.getText().toString());

            // 验证跟手胶囊指示器在滑动进度下可正常测量和绘制
            CapsuleBannerIndicator capsule = (CapsuleBannerIndicator) banner.getIndicator();
            assertEquals(5, capsule.getPageCount());
            assertEquals(0, capsule.getSelectedIndex());
            capsule.onPageScrolled(0, 0.45f, 120);
            assertEquals(0.45f, capsule.getScrollOffset(), 0.001f);
            capsule.measure(
                    View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(60, View.MeasureSpec.AT_MOST));
            capsule.layout(0, 0, capsule.getMeasuredWidth(), capsule.getMeasuredHeight());
            Bitmap bmp = Bitmap.createBitmap(
                    Math.max(1, capsule.getMeasuredWidth()),
                    Math.max(1, capsule.getMeasuredHeight()),
                    Bitmap.Config.ARGB_8888);
            capsule.draw(new Canvas(bmp));
            bmp.recycle();

            // 切换为默认平移后 PageTransformer 为 null，再切换为 3D 立方体恢复非空
            activity.findViewById(R.id.banner_transition_default).performClick();
            assertNull(banner.getPageTransformer());
            assertEquals("1 / 5 · 默认平移", badge.getText().toString());

            activity.findViewById(R.id.banner_transition_cube).performClick();
            assertNotNull(banner.getPageTransformer());
            assertEquals("1 / 5 · 3D 立方体", badge.getText().toString());

            // 切换指示器：跟手胶囊 -> 数字角标 -> 默认圆点 -> 数字角标
            activity.findViewById(R.id.banner_indicator_badge).performClick();
            assertTrue(banner.getIndicator() instanceof BadgeBannerIndicator);
            assertEquals("1 / 5", ((TextView) banner.getIndicator().getIndicatorView()).getText().toString());

            activity.findViewById(R.id.banner_indicator_dots).performClick();
            assertTrue(banner.getIndicator() instanceof BannerPointLayout);

            activity.findViewById(R.id.banner_indicator_badge).performClick();
            assertTrue(banner.getIndicator() instanceof BadgeBannerIndicator);

            // 隐藏指示器并在重建后保持动画、指示器样式与显隐状态
            activity.findViewById(R.id.banner_indicator_toggle).performClick();
            assertEquals(View.GONE, banner.getIndicator().getIndicatorView().getVisibility());

            controller.recreate();
            shadowOf(Looper.getMainLooper()).idle();
            activity = controller.get();
            banner = activity.findViewById(R.id.first_banner);
            badge = activity.findViewById(R.id.banner_status_badge);

            assertNotNull(banner.getPageTransformer());
            assertEquals("1 / 5 · 3D 立方体", badge.getText().toString());
            assertTrue(banner.getIndicator() instanceof BadgeBannerIndicator);
            assertEquals(View.GONE, banner.getIndicator().getIndicatorView().getVisibility());
            assertEquals("显示指示器",
                    activity.<TextView>findViewById(R.id.banner_indicator_toggle).getText().toString());
        }
    }

    /** Verifies that the first theme change switches away from system night mode and is saved. */
    @Test
    @Config(qualifiers = "zh-rCN-night")
    public void themeFollowsActualModeOnFirstClick() {
        int previous = AppCompatDelegate.getDefaultNightMode();
        try (var controller = Robolectric.buildActivity(MoreFeaturesActivity.class).setup()) {
            shadowOf(Looper.getMainLooper()).idle();
            var activity = controller.get();
            RecyclerView menu = activity.findViewById(R.id.first_recyclerview);
            menu.findViewHolderForAdapterPosition(0).itemView.performClick();
            assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.getDefaultNightMode());
            var settings = activity.getSharedPreferences(Preferences.FileName.SYSTEM, Context.MODE_PRIVATE);
            assertEquals(Boolean.FALSE, settings.getAll().get("isNight"));
        } finally {
            AppCompatDelegate.setDefaultNightMode(previous);
        }
    }

    /** Ensures the loading example switches from a visible spinner to an empty state. */
    @Test
    public void loadingExampleShowsEmptyState() {
        try (var controller = Robolectric.buildActivity(LoadingDemoActivity.class).setup()) {
            var activity = controller.get();
            assertEquals(View.VISIBLE, activity.findViewById(R.id.feature_progress).getVisibility());
            shadowOf(Looper.getMainLooper()).idleFor(6, TimeUnit.SECONDS);
            assertEquals(View.GONE, activity.findViewById(R.id.feature_progress).getVisibility());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.feature_empty).getVisibility());
        }
    }

    /** Opens the remaining demos and checks their main controls after layout inflation. */
    @Test
    public void legacyDemoScreensOpen() {
        try (var controller = Robolectric.buildActivity(CollapsingToolbarActivity.class).setup()) {
            assertNotNull(controller.get().findViewById(R.id.collapsing_toolbar));
        }
        try (var controller = Robolectric.buildActivity(RotationDemoActivity.class).setup()) {
            assertNotNull(controller.get().findViewById(R.id.anim_arc).getAnimation());
        }
        try (var controller = Robolectric.buildActivity(RxJavaActivity.class).setup()) {
            assertTrue(controller.get().findViewById(R.id.rx_main_click).performClick());
        }
    }
}
