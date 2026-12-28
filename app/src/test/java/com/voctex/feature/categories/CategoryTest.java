package com.voctex.feature.categories;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Dialog;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.viewpager2.widget.ViewPager2;

import com.voctex.R;
import com.voctex.feature.currency.CurrencyActivity;
import com.voctex.feature.examples.animation.LoadingDemoActivity;
import com.voctex.feature.examples.animation.RotationDemoActivity;
import com.voctex.feature.examples.contacts.ContactsDemoActivity;
import com.voctex.feature.examples.gallery.view.CollapsingToolbarActivity;
import com.voctex.feature.examples.gallery.view.LayoutGalleryActivity;
import com.voctex.feature.examples.tabs.SlidingTabsActivity;
import com.voctex.feature.home.MainActivity;
import com.voctex.feature.notes.NotesActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37}, qualifiers = "zh-rCN-night")
public class CategoryTest {
    /** 打开分类页并等待卡片完成布局。 */
    private static void open(MainActivity activity) {
        activity.<ViewPager2>findViewById(R.id.viewPager).setCurrentItem(1, false);
        activity.getSupportFragmentManager().executePendingTransactions();
        shadowOf(Looper.getMainLooper()).idle();
    }

    /** 根据当前筛选结果中的序号定位卡片，兼容不同列数。 */
    private static View card(MainActivity activity, int index) {
        ViewGroup grid = activity.findViewById(R.id.category_grid);
        for (int i = 0; i < grid.getChildCount(); i++) {
            ViewGroup row = (ViewGroup) grid.getChildAt(i);
            if (index < row.getChildCount()) return row.getChildAt(index);
            index -= row.getChildCount();
        }
        throw new AssertionError("No matching category card");
    }

    /** 验证星标不触发跳转、收藏及筛选跨重建恢复、取消收藏和空状态返回。 */
    @Test
    public void savesAndRemovesFavorites() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            open(activity);
            assertEquals("10 项", activity.<TextView>findViewById(R.id.category_count).getText());
            card(activity, 0).findViewById(R.id.category_star).performClick();
            org.junit.Assert.assertNull(shadowOf(activity).getNextStartedActivity());
            activity.findViewById(R.id.category_saved).performClick();
            controller.recreate();
            activity = controller.get();
            shadowOf(Looper.getMainLooper()).idle();
            assertTrue(activity.findViewById(R.id.category_saved).isSelected());
            assertEquals("1 项", activity.<TextView>findViewById(R.id.category_count).getText());
            assertEquals("备忘录", card(activity, 0).<TextView>findViewById(R.id.category_title).getText());
            card(activity, 0).findViewById(R.id.category_star).performClick();
            assertEquals(View.VISIBLE, activity.findViewById(R.id.category_empty).getVisibility());
            activity.findViewById(R.id.category_browse).performClick();
            assertTrue(activity.findViewById(R.id.category_all).isSelected());
        }
    }

    /** 验证各分类中的独立页面、可重复打开的动画窗口及日历标签跳转。 */
    @Test
    public void opensFilteredToolsAndPreviews() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            open(activity);
            activity.findViewById(R.id.category_ui).performClick();
            assertTargets(activity, SlidingTabsActivity.class, LayoutGalleryActivity.class, CollapsingToolbarActivity.class, ContactsDemoActivity.class);
            activity.findViewById(R.id.category_motion).performClick();
            assertTargets(activity, null, LoadingDemoActivity.class, RotationDemoActivity.class);
            for (int i = 0; i < 2; i++) {
                card(activity, 0).performClick();
                shadowOf(Looper.getMainLooper()).idle();
                Dialog preview = ShadowDialog.getLatestDialog();
                assertTrue(preview.isShowing());
                assertNotNull(preview.findViewById(R.id.view5));
                assertNotNull(preview.findViewById(R.id.view6));
                preview.dismiss();
                shadowOf(Looper.getMainLooper()).idle();
            }
            activity.findViewById(R.id.category_daily).performClick();
            assertTargets(activity, NotesActivity.class, null, CurrencyActivity.class);
            card(activity, 1).performClick();
            assertEquals(2, activity.<ViewPager2>findViewById(R.id.viewPager).getCurrentItem());
        }
    }

    /** 检查分组数量并校验各卡片启动的 Activity，跳过内部导航卡片。 */
    private static void assertTargets(MainActivity activity, Class<?>... targets) {
        assertEquals(targets.length + " 项", activity.<TextView>findViewById(R.id.category_count).getText());
        for (int i = 0; i < targets.length; i++) {
            if (targets[i] == null) continue;
            card(activity, i).performClick();
            assertEquals(targets[i].getName(), shadowOf(activity).getNextStartedActivity()
                    .resolveActivityInfo(activity.getPackageManager(), 0).name);
        }
    }
}
