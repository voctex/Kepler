package com.voctex.core.ui;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

/** 子页面通过 Fragment Result 请求导航，无需访问宿主的布局与标签下标。 */
public final class HomeNavigation {
    public static final String OPEN_CALENDAR = "home.openCalendar";

    /** 将切换日历的请求交给宿主 FragmentManager。 */
    public static void openCalendar(Fragment source) {
        source.getParentFragmentManager().setFragmentResult(OPEN_CALENDAR, new Bundle());
    }
}
