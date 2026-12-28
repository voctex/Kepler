package com.voctex.feature.home;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.voctex.R;
import com.voctex.feature.categories.CategoriesFragment;
import com.voctex.feature.notes.CalendarFragment;
import com.voctex.feature.profile.ProfileFragment;

/** 由 ViewPager2 管理各标签的 Fragment 状态和生命周期。 */
final class HomePagerAdapter extends FragmentStateAdapter {
    static final int CALENDAR = 2;
    private static final int[] ICONS = {R.drawable.ic_home_discover, R.drawable.ic_home_grid,
            R.drawable.ic_home_calendar, R.drawable.ic_home_profile};

    /** 将分页状态绑定到首页宿主。 */
    HomePagerAdapter(FragmentActivity host) {
        super(host);
    }

    /** 按标签顺序返回图标资源。 */
    static int icon(int position) {
        return ICONS[position];
    }

    /** 为指定标签创建页面，已恢复的页面由 FragmentManager 复用。 */
    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return switch (position) {
            case 0 -> new RecommendationsFragment();
            case 1 -> new CategoriesFragment();
            case CALENDAR -> new CalendarFragment();
            case 3 -> new ProfileFragment();
            default -> throw new IndexOutOfBoundsException("Home page " + position);
        };
    }

    /** 返回底部标签数量。 */
    @Override
    public int getItemCount() {
        return ICONS.length;
    }
}
