package com.voctex.feature.notes;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import com.voctex.R;
import com.voctex.data.notes.Note;
import com.voctex.data.notes.TestNotes;
import com.voctex.feature.home.MainActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37}, qualifiers = "zh-rCN-night")
public class NotesTest {
    /** 系统返回与工具栏返回共用草稿确认流程，取消后文本仍保留。 */
    @Test
    public void backDispatcherProtectsUnsavedDraft() throws InterruptedException {
        try (var controller = Robolectric.buildActivity(NotesActivity.class).setup()) {
            var activity = controller.get();
            awaitReady(activity);
            activity.findViewById(R.id.notes_action).performClick();
            EditText body = activity.findViewById(R.id.notes_body);
            body.setText("临时记录");
            activity.getOnBackPressedDispatcher().onBackPressed();
            AlertDialog confirm = (AlertDialog) ShadowDialog.getLatestDialog();
            confirm.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals("临时记录", body.getText().toString());
            activity.findViewById(R.id.notes_back).performClick();
            confirm = (AlertDialog) ShadowDialog.getLatestDialog();
            confirm.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(View.GONE, activity.findViewById(R.id.notes_editor).getVisibility());
            assertEquals(0, activity.<ListView>findViewById(R.id.notes_list).getCount());
        }
    }

    /** 确认重开数据库后仍能读取全文、更新指定行和单独删除。 */
    @Test
    public void persistsFullNotesAndOrdersSummaries() {
        var app = RuntimeEnvironment.getApplication();
        String body = "正文".repeat(125);
        try (var db = TestNotes.open(app)) {
            assertTrue(db.save(0, "第一条", body));
            assertTrue(db.save(0, "第二条", "内容"));
        }
        try (var db = TestNotes.open(app)) {
            var rows = db.list();
            assertEquals(2, rows.size());
            assertEquals("第二条", rows.get(0).title);
            assertEquals(160, rows.get(1).body.length());
            long id = rows.get(1).id;
            assertEquals(body, db.find(id).body);
            assertTrue(db.save(id, "编辑", body));
            assertEquals("编辑", db.find(id).title);
            assertTrue(db.delete(id));
            assertNull(db.find(id));
            assertEquals(1, db.list().size());
        }
    }

    /** 等待后台数据库操作和主线程列表更新完成。 */
    private static void awaitReady(NotesActivity activity) throws InterruptedException {
        NotesViewModel model = new ViewModelProvider(activity).get(NotesViewModel.class);
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (model.result.getValue() == NotesViewModel.Result.BUSY && System.nanoTime() < deadline) {
            Thread.sleep(10);
            shadowOf(Looper.getMainLooper()).idle();
        }
        assertEquals(NotesViewModel.Result.READY, model.result.getValue());
    }

    /** 等待 ViewPager2 布局后验证日历按周过滤、今天标记，以及从日历打开全文后直接返回。 */
    @Test
    public void calendarOpensUpdatedNote() throws InterruptedException {
        var app = RuntimeEnvironment.getApplication();
        String text = "日历".repeat(120);
        try (var db = TestNotes.open(app)) {
            assertTrue(db.save(0, "今天", text));
        }
        try (var home = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = home.get();
            ViewPager2 pager = activity.findViewById(R.id.viewPager);
            pager.setCurrentItem(2, false);
            shadowOf(Looper.getMainLooper()).idle();
            activity.getSupportFragmentManager().executePendingTransactions();
            assertEquals("日历", activity.<com.google.android.material.tabs.TabLayout>findViewById(R.id.tabLayout).getTabAt(2).getText());
            ListView list = activity.findViewById(R.id.calendar_list);
            long deadline = System.nanoTime() + 5_000_000_000L;
            while (list.getCount() == 0 && System.nanoTime() < deadline) {
                Thread.sleep(10);
                shadowOf(Looper.getMainLooper()).idle();
            }
            assertEquals(1, list.getCount());
            LinearLayout week = activity.findViewById(R.id.calendar_week);
            assertEquals(7, week.getChildCount());
            int selected = 0;
            while (selected < 7 && !week.getChildAt(selected).isSelected()) selected++;
            assertTrue(selected < 7);
            assertTrue(((TextView) week.getChildAt(selected)).getText().toString().endsWith("•"));
            week.getChildAt((selected + 1) % 7).performClick();
            assertEquals(0, list.getCount());
            activity.findViewById(R.id.calendar_previous).performClick();
            assertEquals(0, list.getCount());
            activity.findViewById(R.id.calendar_today).performClick();
            assertEquals(1, list.getCount());
            list.performItemClick(list.getAdapter().getView(0, null, list), 0, 0);
            var intent = shadowOf(activity).getNextStartedActivity();
            try (var editor = Robolectric.buildActivity(NotesActivity.class, intent).setup()) {
                awaitReady(editor.get());
                EditText body = editor.get().findViewById(R.id.notes_body);
                assertEquals(text, body.getText().toString());
                editor.get().onBackPressed();
                assertTrue(editor.get().isFinishing());
            }
        }
    }

    /** 验证空白拦截、草稿恢复、列表展示、长文编辑和确认删除。 */
    @Test
    public void managesNotesFromList() throws InterruptedException {
        try (var controller = Robolectric.buildActivity(NotesActivity.class).setup()) {
            var activity = controller.get();
            awaitReady(activity);
            assertEquals(View.VISIBLE, activity.findViewById(R.id.notes_empty).getVisibility());
            activity.findViewById(R.id.notes_start).performClick();
            activity.findViewById(R.id.notes_action).performClick();
            EditText body = activity.findViewById(R.id.notes_body);
            assertNotNull(body.getError());
            String text = "记录".repeat(130);
            body.setText(text);
            controller.recreate();
            activity = controller.get();
            assertEquals(text, ((EditText) activity.findViewById(R.id.notes_body)).getText().toString());
            activity.findViewById(R.id.notes_action).performClick();
            awaitReady(activity);
            ListView list = activity.findViewById(R.id.notes_list);
            assertEquals(1, list.getCount());
            View row = list.getAdapter().getView(0, null, list);
            assertEquals("无标题", ((TextView) row.findViewById(R.id.note_name)).getText());
            list.performItemClick(row, 0, 0);
            awaitReady(activity);
            assertEquals(text, ((EditText) activity.findViewById(R.id.notes_body)).getText().toString());
            ((EditText) activity.findViewById(R.id.notes_title)).setText("更新");
            activity.findViewById(R.id.notes_action).performClick();
            awaitReady(activity);
            assertEquals(1, list.getCount());
            assertEquals("更新", ((Note) list.getItemAtPosition(0)).title);
            list.performItemClick(row, 0, 0);
            awaitReady(activity);
            activity.findViewById(R.id.notes_delete).performClick();
            AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            awaitReady(activity);
            assertEquals(0, list.getCount());
        }
    }
}
