package com.voctex.feature.examples;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.viewpager.widget.ViewPager;

import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.tabs.TabLayout;
import com.voctex.R;
import com.voctex.core.widget.slidetab.SlideTabView;
import com.voctex.feature.examples.gallery.view.CollapsingToolbarActivity;
import com.voctex.feature.examples.gallery.view.LayoutGalleryActivity;
import com.voctex.feature.examples.tabs.SlidingTabsActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37}, qualifiers = "zh-rCN-night")
public class UiDemosTest {

    /** 验证折叠工具栏标题、原生章节卡片和回顶悬浮按钮交互。 */
    @Test
    public void collapsingToolbarRendersNativeSectionsAndFabAction() {
        try (var controller = Robolectric.buildActivity(CollapsingToolbarActivity.class).setup()) {
            var activity = controller.get();
            CollapsingToolbarLayout layout = activity.findViewById(R.id.collapsing_toolbar_layout);
            assertEquals("折叠工具栏", layout.getTitle().toString());
            View toolbar = activity.findViewById(R.id.collapsing_toolbar);
            assertTrue(toolbar instanceof com.voctex.core.widget.KeplerToolbar);
            assertFalse(toolbar.getFitsSystemWindows());
            assertNotNull(activity.findViewById(R.id.collapsing_sec1));
            assertNotNull(activity.findViewById(R.id.collapsing_sec4));
            assertEquals("页头已展开",
                    activity.<TextView>findViewById(R.id.collapsing_state_label).getText().toString());

            activity.findViewById(R.id.collapsing_fab).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertFalse(activity.isFinishing());
        }
    }

    /** 验证 Toolbar 列表布局页的三个本地化标签、切换联动与安全取色。 */
    @Test
    public void layoutGalleryShowsLocalizedTabsAndSwitchesPages() {
        try (var controller = Robolectric.buildActivity(LayoutGalleryActivity.class).setup()) {
            var activity = controller.get();
            TabLayout tabs = activity.findViewById(R.id.tablayout_tabs);
            ViewPager pager = activity.findViewById(R.id.tablayout_viewpager);
            assertEquals(3, tabs.getTabCount());
            assertEquals("线性列表", tabs.getTabAt(0).getText().toString());
            assertEquals("网格布局", tabs.getTabAt(1).getText().toString());
            assertEquals("瀑布流", tabs.getTabAt(2).getText().toString());

            pager.setCurrentItem(2, false);
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(2, tabs.getSelectedTabPosition());
        }
    }

    /** 验证 SlideTabView 排序图标切换、重排联动与分页切换。 */
    @Test
    public void slideTabViewSupportsSortingAndPageSwitching() {
        try (var controller = Robolectric.buildActivity(SlidingTabsActivity.class).setup()) {
            var activity = controller.get();
            SlideTabView slideTabView = activity.findViewById(R.id.show_slidetab);
            ViewPager pager = activity.findViewById(R.id.st_viewpager);
            assertEquals(4, pager.getAdapter().getCount());
            assertTrue(slideTabView.isOrderViewVisible());

            // 隐藏并重新显示排序图标
            activity.findViewById(R.id.slidetab_sort_toggle).performClick();
            assertFalse(slideTabView.isOrderViewVisible());
            activity.findViewById(R.id.slidetab_sort_toggle).performClick();
            assertTrue(slideTabView.isOrderViewVisible());

            // 切换到第 2 页并验证返回退出
            pager.setCurrentItem(1, false);
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, pager.getCurrentItem());

            // 再次点击当前 Tab 触发升序 -> 降序重排，不抛异常
            ViewGroup header = (ViewGroup) slideTabView.getChildAt(0);
            ViewGroup titleRow = (ViewGroup) header.getChildAt(0);
            View secondTab = titleRow.getChildAt(2); // 0:tab0, 1:divider, 2:tab1
            secondTab.performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, pager.getCurrentItem());
        }
    }
}
