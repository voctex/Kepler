package com.voctex.feature.examples.menu;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.ViewPager;

import com.voctex.R;
import com.voctex.banner.BannerLayout;
import com.voctex.core.util.Preferences;
import com.voctex.feature.examples.animation.LoadingDemoActivity;
import com.voctex.feature.examples.animation.RotationDemoActivity;
import com.voctex.feature.examples.contacts.ContactsDemoActivity;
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
                    CollapsingToolbarActivity.class, ContactsDemoActivity.class, RotationDemoActivity.class,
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
        try (var controller = Robolectric.buildActivity(ContactsDemoActivity.class).setup()) {
            assertNotNull(controller.get().findViewById(R.id.contact_recyclerview));
        }
        try (var controller = Robolectric.buildActivity(RotationDemoActivity.class).setup()) {
            assertNotNull(controller.get().findViewById(R.id.anim_arc).getAnimation());
        }
        try (var controller = Robolectric.buildActivity(RxJavaActivity.class).setup()) {
            assertTrue(controller.get().findViewById(R.id.rx_main_click).performClick());
        }
    }
}
