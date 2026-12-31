package com.voctex.feature.categories;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.viewpager2.widget.ViewPager2;

import com.voctex.R;
import com.voctex.codetools.CodeToolsActivity;
import com.voctex.feature.currency.CurrencyActivity;
import com.voctex.feature.examples.animation.LoadingDemoActivity;
import com.voctex.feature.examples.animation.RotationDemoActivity;
import com.voctex.feature.examples.animation.WaveArcDemoActivity;
import com.voctex.feature.examples.gallery.view.CollapsingToolbarActivity;
import com.voctex.feature.examples.gallery.view.LayoutGalleryActivity;
import com.voctex.feature.examples.nfc.NfcReaderActivity;
import com.voctex.feature.examples.tabs.SlidingTabsActivity;
import com.voctex.feature.history.HistoryTodayActivity;
import com.voctex.feature.home.MainActivity;
import com.voctex.feature.notes.NotesActivity;
import com.voctex.feature.radix.RadixConverterActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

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
            assertEquals("13 项", activity.<TextView>findViewById(R.id.category_count).getText());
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

    /** 验证各分类中的全部工具页面（含扫码、NFC、进制转换）、动效预览及记录标签跳转。 */
    @Test
    public void opensFilteredToolsAndPreviews() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            open(activity);
            activity.findViewById(R.id.category_ui).performClick();
            assertTargets(activity, SlidingTabsActivity.class, LayoutGalleryActivity.class,
                    CollapsingToolbarActivity.class);
            activity.findViewById(R.id.category_motion).performClick();
            assertTargets(activity, WaveArcDemoActivity.class, LoadingDemoActivity.class, RotationDemoActivity.class);
            activity.findViewById(R.id.category_daily).performClick();
            assertTargets(activity, NotesActivity.class, null, CurrencyActivity.class,
                    CodeToolsActivity.class, NfcReaderActivity.class,
                    RadixConverterActivity.class, HistoryTodayActivity.class);
            card(activity, 1).performClick();
            assertEquals(2, activity.<ViewPager2>findViewById(R.id.viewPager).getCurrentItem());
        }
    }

    /** 验证顶部实时搜索、无匹配空状态及清除搜索恢复全部功能。 */
    @Test
    public void searchesEntriesAndClearsQuery() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            open(activity);
            EditText search = activity.findViewById(R.id.category_search);
            View clear = activity.findViewById(R.id.category_search_clear);
            assertEquals(View.GONE, clear.getVisibility());

            search.setText("进制");
            assertEquals(View.VISIBLE, clear.getVisibility());
            assertEquals("1 项", activity.<TextView>findViewById(R.id.category_count).getText());
            assertEquals("进制转换", card(activity, 0).<TextView>findViewById(R.id.category_title).getText());

            search.setText("不存在的功能关键字");
            assertEquals("0 项", activity.<TextView>findViewById(R.id.category_count).getText());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.category_empty).getVisibility());
            assertEquals(activity.getString(R.string.category_search_empty),
                    activity.<TextView>findViewById(R.id.category_empty_title).getText());

            clear.performClick();
            assertEquals("13 项", activity.<TextView>findViewById(R.id.category_count).getText());
            assertEquals(View.GONE, clear.getVisibility());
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
