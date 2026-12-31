package com.voctex.data.notes;

import android.content.Context;

import java.io.Closeable;
import java.util.List;

/** 面向备忘录、日历和个人页的数据接口，调用方在工作线程执行读写。 */
public final class NotesRepository implements Closeable {
    private final NotesDatabase database;
    private final NoteDao dao;

    /** 在指定应用的本地存储中打开数据库。 */
    public NotesRepository(Context context) {
        this(NotesDatabase.builder(context).build());
    }

    /** 注入数据库以便验证真实升级和查询行为。 */
    NotesRepository(NotesDatabase database) {
        this.database = database;
        dao = database.notes();
    }

    /** 按本地日期的开始和结束毫秒值返回统计结果。 */
    public NoteTotals totals(long start, long end) {
        return dao.totals(start, end);
    }

    /** 返回按最新修改时间排列的列表摘要。 */
    public List<Note> list() {
        return dao.summaries();
    }

    /** 按主键加载原始全文。 */
    public Note find(long id) {
        return dao.find(id);
    }

    /** 主键为零时新增，否则只更新已有记录，默认使用当前时间戳。 */
    public boolean save(long id, String title, String body) {
        return save(id, title, body, System.currentTimeMillis());
    }

    /** 主键为零时新增，否则只更新已有记录，并写入指定的记录时间戳。 */
    public boolean save(long id, String title, String body, long updated) {
        Note note = new Note(id == 0 ? null : id, title, body, updated);
        return id == 0 ? dao.insert(note) > 0 : dao.update(note) == 1;
    }

    /** 删除指定主键并报告是否存在对应记录。 */
    public boolean delete(long id) {
        return dao.delete(id) == 1;
    }

    /** 结束当前数据会话并释放 Room 连接。 */
    @Override
    public void close() {
        database.close();
    }
}
