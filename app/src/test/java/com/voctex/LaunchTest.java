package com.voctex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.view.ContextThemeWrapper;
import android.widget.TabHost;

import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;
import com.voctex.activity.SlideTabUIA;
import com.voctex.fragment.FourthFragment;
import com.voctex.ui.tablayout.view.TabLayoutUIA;
import com.voctex.view.TitleBarLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37})
public class LaunchTest {
    @Test
    public void toolbarAcceptsNestedThemeWrappers() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            var themed = new ContextThemeWrapper(controller.get(), R.style.AppBaseTheme_Main);
            new TitleBarLayout(new ContextThemeWrapper(themed, R.style.AppBaseTheme_Toolbar));
        }
    }

    @Test
    @Config(qualifiers = "zh-rCN-night")
    public void homeOpensInChineseNightMode() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            shadowOf(Looper.getMainLooper()).idle();
            TabHost tabs = controller.get().findViewById(R.id.main_tabhost);
            assertEquals("推荐", tabs.getCurrentTabTag());
            assertNotNull(controller.get().findViewById(R.id.first_banner));
        }
    }

    @Test
    public void launcherOpensHomeAndSurvivesRecreation() {
        var app = RuntimeEnvironment.getApplication();
        var pm = app.getPackageManager();
        var launch = pm.getLaunchIntentForPackage(app.getPackageName());
        assertNotNull(launch);
        assertEquals(MainActivity.class.getName(), launch.resolveActivityInfo(pm, 0).targetActivity);
        try (var controller = Robolectric.buildActivity(MainActivity.class, launch).setup()) {
            shadowOf(Looper.getMainLooper()).idle();
            assertNotNull(controller.get().findViewById(R.id.first_banner));
            controller.recreate();
            shadowOf(Looper.getMainLooper()).idle();
            TabHost tabs = controller.get().findViewById(R.id.main_tabhost);
            assertEquals(0, tabs.getCurrentTab());
            assertNotNull(controller.get().findViewById(R.id.first_banner));
        }
    }

    @Test
    public void bottomTabsDetachAndRestoreHome() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            var activity = controller.get();
            TabHost tabs = activity.findViewById(R.id.main_tabhost);
            tabs.setCurrentTab(3);
            activity.getSupportFragmentManager().executePendingTransactions();
            assertTrue(activity.getSupportFragmentManager()
                    .findFragmentById(R.id.main_content) instanceof FourthFragment);
            tabs.setCurrentTab(0);
            activity.getSupportFragmentManager().executePendingTransactions();
            assertNotNull(activity.findViewById(R.id.first_banner));
        }
    }

    @Test
    public void materialTabsFollowViewPager() {
        try (var controller = Robolectric.buildActivity(TabLayoutUIA.class).setup()) {
            TabLayout tabs = controller.get().findViewById(R.id.tablayout_tabs);
            ViewPager pager = controller.get().findViewById(R.id.tablayout_viewpager);
            assertEquals(3, tabs.getTabCount());
            pager.setCurrentItem(1, false);
            assertEquals(1, tabs.getSelectedTabPosition());
        }
    }

    @Test
    public void slideTabsAllowPageChangeAndBack() {
        try (var controller = Robolectric.buildActivity(SlideTabUIA.class).setup()) {
            var activity = controller.get();
            ViewPager pager = activity.findViewById(R.id.st_viewpager);
            assertEquals(4, pager.getAdapter().getCount());
            pager.setCurrentItem(2, false);
            assertEquals(2, pager.getCurrentItem());
            activity.onBackPressed();
            shadowOf(Looper.getMainLooper()).idle();
            assertTrue(activity.isFinishing());
        }
    }
}
