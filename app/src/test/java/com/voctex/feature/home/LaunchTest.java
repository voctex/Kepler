package com.voctex.feature.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.view.ContextThemeWrapper;

import androidx.viewpager.widget.ViewPager;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.voctex.R;
import com.voctex.core.widget.KeplerToolbar;
import com.voctex.feature.examples.gallery.view.LayoutGalleryActivity;
import com.voctex.feature.examples.tabs.SlidingTabsActivity;
import com.voctex.feature.profile.ProfileFragment;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37})
public class LaunchTest {
    /** Confirms that the renamed toolbar still resolves a wrapped activity context. */
    @Test
    public void toolbarAcceptsNestedThemeWrappers() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            var themed = new ContextThemeWrapper(controller.get(), R.style.AppBaseTheme_Main);
            new KeplerToolbar(new ContextThemeWrapper(themed, R.style.AppBaseTheme_Toolbar));
        }
    }

    /** Verifies all tabs and recommendation destinations, including the private NFC reader. */
    @Test
    @Config(qualifiers = "zh-rCN-night")
    public void homeOpensInChineseNightMode() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            shadowOf(Looper.getMainLooper()).idle();
            TabLayout tabs = controller.get().findViewById(R.id.tabLayout);
            assertEquals(0, tabs.getSelectedTabPosition());
            assertEquals("推荐", tabs.getTabAt(0).getText());
            assertEquals(4, tabs.getTabCount());
            for (int i = 0; i < tabs.getTabCount(); i++) {
                assertNotNull(tabs.getTabAt(i).getIcon());
            }
            assertRecommendations(controller.get());
            controller.get().findViewById(R.id.notes_entry).performClick();
            assertEquals(com.voctex.feature.notes.NotesActivity.class.getName(),
                    shadowOf(controller.get()).getNextStartedActivity().getComponent().getClassName());
            var card = controller.get().findViewById(R.id.currency_entry);
            android.widget.TextView title = card.findViewById(R.id.entry_title);
            assertEquals("汇率转换", title.getText());
            card.performClick();
            var intent = shadowOf(controller.get()).getNextStartedActivity();
            assertEquals(com.voctex.feature.currency.CurrencyActivity.class.getName(),
                    intent.resolveActivityInfo(controller.get().getPackageManager(), 0).name);
            var codes = controller.get().findViewById(R.id.codes_entry);
            assertEquals("扫码与生成", codes.<android.widget.TextView>findViewById(R.id.entry_title).getText());
            codes.performClick();
            var tools = shadowOf(controller.get()).getNextStartedActivity();
            assertEquals(com.voctex.codetools.CodeToolsActivity.class.getName(),
                    tools.resolveActivityInfo(controller.get().getPackageManager(), 0).name);
            var nfc = controller.get().findViewById(R.id.nfc_entry);
            assertEquals("NFC 读写", nfc.<android.widget.TextView>findViewById(R.id.entry_title).getText());
            nfc.performClick();
            var reader = shadowOf(controller.get()).getNextStartedActivity();
            var info = reader.resolveActivityInfo(controller.get().getPackageManager(), 0);
            assertEquals(com.voctex.feature.examples.nfc.NfcReaderActivity.class.getName(), info.name);
            org.junit.Assert.assertFalse(info.exported);
            var radix = controller.get().findViewById(R.id.radix_entry);
            assertEquals("进制转换", radix.<android.widget.TextView>findViewById(R.id.entry_title).getText());
            radix.performClick();
            var converter = shadowOf(controller.get()).getNextStartedActivity();
            var converterInfo = converter.resolveActivityInfo(controller.get().getPackageManager(), 0);
            assertEquals(com.voctex.feature.radix.RadixConverterActivity.class.getName(), converterInfo.name);
            org.junit.Assert.assertFalse(converterInfo.exported);
            var history = controller.get().findViewById(R.id.history_entry);
            assertEquals("历史上的今天", history.<android.widget.TextView>findViewById(R.id.entry_title).getText());
            history.performClick();
            var historyIntent = shadowOf(controller.get()).getNextStartedActivity();
            var historyInfo = historyIntent.resolveActivityInfo(controller.get().getPackageManager(), 0);
            assertEquals(com.voctex.feature.history.HistoryTodayActivity.class.getName(), historyInfo.name);
            org.junit.Assert.assertFalse(historyInfo.exported);
            var more = controller.get().findViewById(R.id.more_features_entry);
            android.widget.TextView moreTitle = more.findViewById(R.id.entry_title);
            assertEquals("更多功能", moreTitle.getText());
            more.performClick();
            var features = shadowOf(controller.get()).getNextStartedActivity();
            assertEquals(com.voctex.feature.examples.menu.MoreFeaturesActivity.class.getName(),
                    features.resolveActivityInfo(controller.get().getPackageManager(), 0).name);
        }
    }

    /** Checks that all seven recommendation cards survive a return to the home page. */
    private static void assertRecommendations(MainActivity activity) {
        assertNotNull(activity.findViewById(R.id.notes_entry));
        assertNotNull(activity.findViewById(R.id.currency_entry));
        assertNotNull(activity.findViewById(R.id.codes_entry));
        assertNotNull(activity.findViewById(R.id.nfc_entry));
        assertNotNull(activity.findViewById(R.id.radix_entry));
        assertNotNull(activity.findViewById(R.id.history_entry));
        assertNotNull(activity.findViewById(R.id.more_features_entry));
        assertNull(activity.findViewById(R.id.first_banner));
        assertNull(activity.findViewById(R.id.first_recyclerview));
    }

    /** Verifies logo expiry and the cards before and after restoring the home page. */
    @Test
    public void launcherOpensHomeAndSurvivesRecreation() {
        var app = RuntimeEnvironment.getApplication();
        var pm = app.getPackageManager();
        var launch = pm.getLaunchIntentForPackage(app.getPackageName());
        assertNotNull(launch);
        assertEquals("com.voctex.activity.StartActivity", launch.getComponent().getClassName());
        assertEquals(MainActivity.class.getName(), launch.resolveActivityInfo(pm, 0).targetActivity);
        try (var controller = Robolectric.buildActivity(MainActivity.class, launch).setup()) {
            var main = shadowOf(Looper.getMainLooper());
            main.idleFor(500, java.util.concurrent.TimeUnit.MILLISECONDS);
            assertNotNull(controller.get().findViewById(R.id.launch_logo));
            main.idleFor(300, java.util.concurrent.TimeUnit.MILLISECONDS);
            assertNull(controller.get().findViewById(R.id.launch_logo));
            assertRecommendations(controller.get());
            controller.recreate();
            shadowOf(Looper.getMainLooper()).idle();
            assertNull(controller.get().findViewById(R.id.launch_logo));
            ViewPager2 pager = controller.get().findViewById(R.id.viewPager);
            assertEquals(0, pager.getCurrentItem());
            assertRecommendations(controller.get());
        }
    }

    /** Checks the resumed ViewPager2 fragment and all cards after the next layout pass. */
    @Test
    public void homeTabsFollowViewPager() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            var activity = controller.get();
            TabLayout tabs = activity.findViewById(R.id.tabLayout);
            ViewPager2 pager = activity.findViewById(R.id.viewPager);
            assertEquals(4, tabs.getTabCount());
            tabs.selectTab(tabs.getTabAt(3));
            shadowOf(Looper.getMainLooper()).idle();
            activity.getSupportFragmentManager().executePendingTransactions();
            assertEquals(3, pager.getCurrentItem());
            assertTrue(activity.getSupportFragmentManager().getFragments().stream()
                    .anyMatch(fragment -> fragment instanceof ProfileFragment && fragment.isResumed()));
            pager.setCurrentItem(0, false);
            shadowOf(Looper.getMainLooper()).idle();
            activity.getSupportFragmentManager().executePendingTransactions();
            assertEquals(0, tabs.getSelectedTabPosition());
            assertRecommendations(activity);
        }
    }

    @Test
    public void materialTabsFollowViewPager() {
        try (var controller = Robolectric.buildActivity(LayoutGalleryActivity.class).setup()) {
            TabLayout tabs = controller.get().findViewById(R.id.tablayout_tabs);
            ViewPager pager = controller.get().findViewById(R.id.tablayout_viewpager);
            assertEquals(3, tabs.getTabCount());
            pager.setCurrentItem(1, false);
            assertEquals(1, tabs.getSelectedTabPosition());
        }
    }

    @Test
    public void slideTabsAllowPageChangeAndBack() {
        try (var controller = Robolectric.buildActivity(SlidingTabsActivity.class).setup()) {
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
