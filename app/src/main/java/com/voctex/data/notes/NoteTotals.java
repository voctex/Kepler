package com.voctex.data.notes;

/** 备忘录汇总结果，不依赖页面或 ViewModel。 */
public final class NoteTotals {
    public final long count, today, characters;

    /** 保存总条数、今日更新数和全部正文字数。 */
    public NoteTotals(long count, long today, long characters) {
        this.count = count;
        this.today = today;
        this.characters = characters;
    }
}
