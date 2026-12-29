package com.voctex.feature.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.navigation.NavigationView;
import com.google.android.material.tabs.TabLayout;
import com.voctex.R;
import com.voctex.databinding.NavigationHeaderBinding;
import com.voctex.feature.currency.CurrencyActivity;
import com.voctex.feature.examples.menu.MoreFeaturesActivity;
import com.voctex.feature.notes.NotesActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.concurrent.TimeUnit;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37})
public class DrawerTest {
    /** 验证侧边栏、底部标签与分页双向同步，重建后保留选中项。 */
    @Test
    public void pageSelectionFollowsPagerAndSurvivesRecreation() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            var activity = controller.get();
            NavigationView menu = activity.findViewById(R.id.navigation_view);
            TabLayout tabs = activity.findViewById(R.id.tabLayout);
            ViewPager2 pager = activity.findViewById(R.id.viewPager);
            int[] pages = {R.id.drawer_recommendations, R.id.drawer_categories,
                    R.id.drawer_calendar, R.id.drawer_profile};
            assertEquals(pages[0], menu.getCheckedItem().getItemId());
            for (int i = 0; i < pages.length; i++) {
                assertTrue(menu.getMenu().performIdentifierAction(pages[i], 0));
                shadowOf(Looper.getMainLooper()).idle();
                assertEquals(i, pager.getCurrentItem());
                assertEquals(i, tabs.getSelectedTabPosition());
                assertEquals(pages[i], menu.getCheckedItem().getItemId());
            }
            tabs.selectTab(tabs.getTabAt(0));
            assertEquals(R.id.drawer_recommendations, menu.getCheckedItem().getItemId());
            pager.setCurrentItem(2, false);
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(R.id.drawer_calendar, menu.getCheckedItem().getItemId());
            controller.recreate();
            shadowOf(Looper.getMainLooper()).idle();
            menu = controller.get().findViewById(R.id.navigation_view);
            assertEquals(R.id.drawer_calendar, menu.getCheckedItem().getItemId());
        }
    }

    /** 验证三个工具均能启动目标页面，关闭抽屉并保留原来的分类标签。 */
    @Test
    public void shortcutsPreserveCurrentPage() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            var activity = controller.get();
            NavigationView menu = activity.findViewById(R.id.navigation_view);
            DrawerLayout drawer = activity.findViewById(R.id.drawer_layout);
            ViewPager2 pager = activity.findViewById(R.id.viewPager);
            pager.setCurrentItem(1, false);
            shadowOf(Looper.getMainLooper()).idle();
            int[] tools = {R.id.drawer_notes, R.id.drawer_currency, R.id.drawer_more};
            Class<?>[] targets = {NotesActivity.class, CurrencyActivity.class, MoreFeaturesActivity.class};
            for (int i = 0; i < tools.length; i++) {
                drawer.openDrawer(menu, false);
                assertTrue(drawer.isDrawerOpen(menu));
                assertTrue(menu.getMenu().performIdentifierAction(tools[i], 0));
                assertFalse(drawer.isDrawerVisible(menu));
                var intent = shadowOf(activity).getNextStartedActivity();
                assertEquals(targets[i].getName(), intent.getComponent().getClassName());
                assertEquals(R.id.drawer_categories, menu.getCheckedItem().getItemId());
                assertEquals(1, pager.getCurrentItem());
            }
        }
    }

    /** 窄屏下完整显示默认昵称，并验证重建后第一次返回只收起侧边栏。 */
    @Test
    @Config(qualifiers = "en-rUS-w320dp-h640dp-night")
    public void backClosesRestoredDrawerOnSmallScreen() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            var activity = controller.get();
            NavigationView menu = activity.findViewById(R.id.navigation_view);
            DrawerLayout drawer = activity.findViewById(R.id.drawer_layout);
            shadowOf(Looper.getMainLooper()).idle();
            drawer.openDrawer(menu, false);
            shadowOf(Looper.getMainLooper()).idle();
            var name = NavigationHeaderBinding.bind(menu.getHeaderView(0)).drawerName;
            assertEquals(0, name.getLayout().getEllipsisCount(name.getLineCount() - 1));
            controller.recreate();
            shadowOf(Looper.getMainLooper()).idle();
            activity = controller.get();
            drawer = activity.findViewById(R.id.drawer_layout);
            menu = activity.findViewById(R.id.navigation_view);
            assertTrue(drawer.isDrawerOpen(menu));
            activity.getOnBackPressedDispatcher().onBackPressed();
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS);
            drawer.computeScroll();
            shadowOf(Looper.getMainLooper()).idle();
            assertFalse(activity.isFinishing());
            assertFalse(drawer.isDrawerVisible(menu));
        }
    }

    /** 验证资料卡能打开个人页，并在下次展开时展示已编辑的昵称与签名。 */
    @Test
    @Config(qualifiers = "zh-rCN-night")
    public void headerReflectsProfileEdits() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            var activity = controller.get();
            NavigationView menu = activity.findViewById(R.id.navigation_view);
            DrawerLayout drawer = activity.findViewById(R.id.drawer_layout);
            var header = NavigationHeaderBinding.bind(menu.getHeaderView(0));
            assertEquals("星际旅人", header.drawerName.getText().toString());
            header.drawerIdentity.performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(R.id.drawer_profile, menu.getCheckedItem().getItemId());
            activity.findViewById(R.id.profile_edit).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            AlertDialog form = (AlertDialog) ShadowDialog.getLatestDialog();
            form.<EditText>findViewById(R.id.profile_input_name).setText("  星星 ");
            form.<EditText>findViewById(R.id.profile_input_bio).setText("今晚看月亮");
            form.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            drawer.openDrawer(menu, false);
            assertEquals("星星", header.drawerName.getText().toString());
            assertEquals("今晚看月亮", header.drawerBio.getText().toString());
        }
    }
}
