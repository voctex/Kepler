package com.voctex.data.notes;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = Note.class, version = 2)
public abstract class NotesDatabase extends RoomDatabase {
    private static final Migration FROM_SQLITE = new Migration(1, 2) {
        /** 旧版表结构与实体一致，仅增加排序索引，保留原主键及自增序列。 */
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE INDEX IF NOT EXISTS index_notes_updated ON notes(updated)");
        }
    };

    /** 为本机原有 notes.db 配置升级路径，禁止破坏性回退。 */
    static Builder<NotesDatabase> builder(Context context) {
        return Room.databaseBuilder(context.getApplicationContext(), NotesDatabase.class, "notes.db")
                .addMigrations(FROM_SQLITE);
    }

    /** 返回 Room 生成的备忘录访问接口。 */
    abstract NoteDao notes();
}
