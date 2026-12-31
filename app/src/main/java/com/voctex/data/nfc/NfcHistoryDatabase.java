package com.voctex.data.nfc;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Dao;
import androidx.room.Database;
import androidx.room.Entity;
import androidx.room.Insert;
import androidx.room.PrimaryKey;
import androidx.room.Query;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.io.File;
import java.util.List;

/** NFC 历史独立存放在应用的免备份目录，不记录标签硬件标识。 */
@Database(entities = NfcHistoryDatabase.Entry.class, version = 1)
public abstract class NfcHistoryDatabase extends RoomDatabase {
    /** 创建页面使用的本地数据库，首次查询或写入时打开文件。 */
    public static NfcHistoryDatabase open(Context context) {
        File file = new File(context.getNoBackupFilesDir(), "nfc_history.db");
        return Room.databaseBuilder(context.getApplicationContext(),
                NfcHistoryDatabase.class, file.getAbsolutePath()).build();
    }

    /** 返回读写历史的访问接口，调用方在工作线程执行。 */
    public abstract History history();

    @Entity(tableName = "nfc_history")
    public static final class Entry {
        @PrimaryKey(autoGenerate = true) public long id;
        public final long created;
        public final boolean written;
        @NonNull public final String preview;
        @NonNull public final byte[] message;

        /** 保存操作时间、方向、列表预览和可原样重写的 NDEF 消息。 */
        public Entry(long created, boolean written, @NonNull String preview, @NonNull byte[] message) {
            this.created = created;
            this.written = written;
            this.preview = preview;
            this.message = message;
        }
    }

    /** 列表只查询摘要，打开详情后再读取二进制内容。 */
    public static final class Summary {
        public long id;
        public long created;
        public boolean written;
        public String preview;
    }

    @Dao
    public interface History {
        /** 每次成功读写新增一条记录，重复的内容独立保存。 */
        @Insert
        void insert(Entry entry);

        /** 按写入数据库的顺序从新到旧返回所有摘要。 */
        @Query("SELECT id, created, written, preview FROM nfc_history ORDER BY id DESC")
        List<Summary> list();

        /** 按主键读取完整消息，已删除时返回空。 */
        @Query("SELECT message FROM nfc_history WHERE id = :id")
        byte[] message(long id);

        /** 只删除所选历史记录并返回受影响的行数，不操作实体标签。 */
        @Query("DELETE FROM nfc_history WHERE id = :id")
        int delete(long id);
    }
}
