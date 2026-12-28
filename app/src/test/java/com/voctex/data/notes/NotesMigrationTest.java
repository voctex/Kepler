package com.voctex.data.notes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37})
public class NotesMigrationTest {
    /** 从真实的 v1 SQLite 表迁移，核对主键、长文、排序、统计和已删除记录的序列。 */
    @Test
    public void upgradesExistingNotesWithoutRebuildingTheTable() {
        Context app = RuntimeEnvironment.getApplication();
        String body = "保留全文\n".repeat(100);
        try (var old = app.openOrCreateDatabase("notes.db", Context.MODE_PRIVATE, null)) {
            old.execSQL("CREATE TABLE notes (_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "title TEXT NOT NULL, body TEXT NOT NULL, updated INTEGER NOT NULL)");
            old.execSQL("INSERT INTO notes VALUES (7, '旧记录', ?, 100)", new Object[]{body});
            old.execSQL("INSERT INTO notes VALUES (8, '另一条', '内容', 50)");
            old.execSQL("INSERT INTO notes VALUES (12, '移除', '', 10)");
            old.execSQL("DELETE FROM notes WHERE _id = 12");
            old.setVersion(1);
        }
        try (var notes = TestNotes.open(app)) {
            assertEquals(2, notes.list().size());
            assertEquals(Long.valueOf(7), notes.list().get(0).id);
            assertEquals(160, notes.list().get(0).body.length());
            assertEquals(body, notes.find(7).body);
            assertEquals("旧记录", notes.find(7).title);
            assertEquals(100, notes.find(7).updated);
            assertEquals(1, notes.totals(100, 101).today);
            assertTrue(notes.save(0, "新增", "正文"));
            assertEquals("新增", notes.find(13).title);
        }
    }
}
