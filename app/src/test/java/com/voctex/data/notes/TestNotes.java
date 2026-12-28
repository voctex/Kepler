package com.voctex.data.notes;

import android.content.Context;

/** 仅在 Robolectric 测试中允许同步准备或核实数据。 */
public final class TestNotes {
    /** 使用生产环境的数据库名称和迁移配置，在测试线程中访问。 */
    public static NotesRepository open(Context context) {
        return new NotesRepository(NotesDatabase.builder(context).allowMainThreadQueries().build());
    }
}
