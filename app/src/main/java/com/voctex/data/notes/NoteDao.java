package com.voctex.data.notes;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
interface NoteDao {
    /** 按最后修改时间和主键倒序返回最多 160 字的摘要。 */
    @Query("SELECT _id, title, substr(body,1,160) AS body, updated FROM notes ORDER BY updated DESC, _id DESC")
    List<Note> summaries();

    /** 按主键读取全文，记录不存在时返回空。 */
    @Query("SELECT * FROM notes WHERE _id = :id")
    Note find(long id);

    /** 新增记录并返回分配的主键。 */
    @Insert
    long insert(Note note);

    /** 按主键更新已有记录，返回受影响行数。 */
    @Update
    int update(Note note);

    /** 删除指定记录并返回受影响行数。 */
    @Query("DELETE FROM notes WHERE _id = :id")
    int delete(long id);

    /** 汇总所有条目与字数，在左闭右开的指定日期区间内统计更新数。 */
    @Query("SELECT COUNT(*) AS count, COUNT(CASE WHEN updated >= :start AND updated < :end THEN 1 END) AS today, "
            + "COALESCE(SUM(length(body)), 0) AS characters FROM notes")
    NoteTotals totals(long start, long end);
}
