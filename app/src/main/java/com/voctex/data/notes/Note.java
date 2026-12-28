package com.voctex.data.notes;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** 沿用旧 SQLite 表名及列定义。可空主键表示新增时由 SQLite 分配。 */
@Entity(tableName = "notes", indices = @Index("updated"))
public final class Note {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "_id")
    @Nullable public final Long id;
    @NonNull public final String title;
    @NonNull public final String body;
    public final long updated;

    /** 保存主键、标题、正文或摘要，以及毫秒时间戳。 */
    public Note(@Nullable Long id, @NonNull String title, @NonNull String body, long updated) {
        this.id = id;
        this.title = title;
        this.body = body;
        this.updated = updated;
    }
}
