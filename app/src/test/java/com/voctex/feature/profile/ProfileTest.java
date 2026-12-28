package com.voctex.feature.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.viewpager2.widget.ViewPager2;

import com.voctex.R;
import com.voctex.app.KeplerApplication;
import com.voctex.data.notes.TestNotes;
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
public class ProfileTest {
    /** 打开个人页并等待分页事务提交。 */
    private static void openProfile(MainActivity activity) {
        activity.<ViewPager2>findViewById(R.id.viewPager).setCurrentItem(3, false);
        activity.getSupportFragmentManager().executePendingTransactions();
        shadowOf(Looper.getMainLooper()).idle();
    }

    /** 验证资料保存、重建恢复、版本说明和两个记录入口。 */
    @Test
    public void profilePersistsAndLinksToNotesAndCalendar() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            openProfile(activity);
            activity.findViewById(R.id.profile_edit).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            AlertDialog form = (AlertDialog) ShadowDialog.getLatestDialog();
            form.<EditText>findViewById(R.id.profile_input_name).setText("  星星 ");
            form.<EditText>findViewById(R.id.profile_input_bio).setText("看星星");
            form.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            controller.recreate();
            activity = controller.get();
            assertEquals(3, activity.<ViewPager2>findViewById(R.id.viewPager).getCurrentItem());
            assertEquals("星星", activity.<TextView>findViewById(R.id.profile_name).getText());
            assertEquals("看星星", activity.<TextView>findViewById(R.id.profile_bio).getText());
            activity.findViewById(R.id.profile_about).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            AlertDialog about = (AlertDialog) ShadowDialog.getLatestDialog();
            assertTrue(about.isShowing());
            about.dismiss();
            activity.findViewById(R.id.profile_notes).performClick();
            assertEquals(NotesActivity.class.getName(),
                    shadowOf(activity).getNextStartedActivity().getComponent().getClassName());
            activity.findViewById(R.id.profile_calendar).performClick();
            assertEquals(2, activity.<ViewPager2>findViewById(R.id.viewPager).getCurrentItem());
        }
    }

    /** 从个人页切换到深色后恢复跟随系统，验证与旧版入口共用设置。 */
    @Test
    public void profileThemeCanFollowSystemAgain() {
        int previous = AppCompatDelegate.getDefaultNightMode();
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            openProfile(activity);
            for (int index : new int[]{2, 0}) {
                activity.findViewById(R.id.profile_theme).performClick();
                shadowOf(Looper.getMainLooper()).idle();
                AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
                dialog.getListView().performItemClick(null, index, index);
                shadowOf(Looper.getMainLooper()).idle();
                assertEquals(index == 2 ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, KeplerApplication.themeMode(activity));
                assertEquals(3, activity.<ViewPager2>findViewById(R.id.viewPager).getCurrentItem());
            }
        } finally {
            AppCompatDelegate.setDefaultNightMode(previous);
        }
    }

    /** 验证汇总使用完整正文，等待 ViewPager2 完成切页后显示最新数据库结果。 */
    @Test
    public void countsFullTextAndRefreshes() throws InterruptedException {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup();
             var db = TestNotes.open(controller.get())) {
            MainActivity activity = controller.get();
            assertTrue(db.save(0, "标题不计入字数", "字".repeat(180)));
            openProfile(activity);
            awaitCount(activity, "1");
            assertEquals("1", activity.<TextView>findViewById(R.id.profile_today).getText());
            assertEquals("180", activity.<TextView>findViewById(R.id.profile_characters).getText());
            assertEquals(0, db.totals(0, 0).today);
            activity.<ViewPager2>findViewById(R.id.viewPager).setCurrentItem(2, false);
            shadowOf(Looper.getMainLooper()).idle();
            assertTrue(db.save(0, "", "你好"));
            openProfile(activity);
            awaitCount(activity, "2");
            assertEquals("182", activity.<TextView>findViewById(R.id.profile_characters).getText());
        }
    }

    /** 等待后台汇总发布指定条数，超时后报告实际显示的值。 */
    private static void awaitCount(MainActivity activity, String expected) throws InterruptedException {
        TextView count = activity.findViewById(R.id.profile_count);
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (!expected.contentEquals(count.getText()) && System.nanoTime() < deadline) {
            Thread.sleep(10);
            shadowOf(Looper.getMainLooper()).idle();
        }
        assertEquals(expected, count.getText().toString());
    }
}
