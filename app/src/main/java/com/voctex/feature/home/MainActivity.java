package com.voctex.feature.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayoutMediator;
import com.voctex.R;
import com.voctex.core.ui.HomeNavigation;
import com.voctex.databinding.ActivityMainBinding;
import com.voctex.databinding.NavigationHeaderBinding;
import com.voctex.feature.currency.CurrencyActivity;
import com.voctex.feature.examples.menu.MoreFeaturesActivity;
import com.voctex.feature.notes.NotesActivity;
import com.voctex.feature.profile.ProfilePreferences;

/** 首页负责启动画面、底部导航和抽屉，分页内容交给各功能 Fragment。 */
public class MainActivity extends AppCompatActivity {
    private static final long LAUNCH_LOGO_MS = 800L;
    private static final int[] DRAWER_PAGES = {R.id.drawer_recommendations, R.id.drawer_categories,
            R.id.drawer_calendar, R.id.drawer_profile};
    private ActivityMainBinding binding;

    /** 初始化首页与分页，抽屉等待系统恢复视图状态后再绑定。 */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.AppBaseTheme_Main);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.viewPager.setAdapter(new HomePagerAdapter(this));
        String[] titles = getResources().getStringArray(R.array.main_tab_texts);
        new TabLayoutMediator(binding.tabLayout, binding.viewPager, true, false,
                (tab, position) -> tab.setText(titles[position]).setIcon(HomePagerAdapter.icon(position))).attach();
        getSupportFragmentManager().setFragmentResultListener(HomeNavigation.OPEN_CALENDAR, this,
                (key, result) -> binding.viewPager.setCurrentItem(HomePagerAdapter.CALENDAR, false));
        if (savedInstanceState == null && Intent.ACTION_MAIN.equals(getIntent().getAction())
                && getIntent().hasCategory(Intent.CATEGORY_LAUNCHER)) {
            showLaunchLogo();
        }
    }

    /** 系统恢复抽屉状态后再同步工具栏、菜单和返回操作，兼容展开时重建页面。 */
    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        var toolbar = binding.appbar.includeToolbar;
        toolbar.setTitle("Kepler");
        setSupportActionBar(toolbar);
        var drawer = binding.drawerLayout;
        var menu = binding.navigationView;
        var header = NavigationHeaderBinding.bind(menu.getHeaderView(0));
        var profile = new ProfilePreferences(this);
        profile.display(header.drawerName, header.drawerBio);
        header.drawerIdentity.setOnClickListener(v -> menu.getMenu().performIdentifierAction(R.id.drawer_profile, 0));
        bindDrawerPages();
        var toggle = new ActionBarDrawerToggle(this, drawer, toolbar, R.string.drawer_open, R.string.drawer_close);
        toggle.getDrawerArrowDrawable().setColor(getColor(android.R.color.white));
        drawer.addDrawerListener(toggle);
        toggle.syncState();
        OnBackPressedCallback back = new OnBackPressedCallback(drawer.isDrawerOpen(menu)) {
            /** 消费当前返回操作并收起菜单。 */
            @Override public void handleOnBackPressed() {
                drawer.closeDrawers();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, back);
        drawer.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            /** 每次打开时读取个人页最新保存的资料并接管返回操作。 */
            @Override public void onDrawerOpened(View view) {
                profile.display(header.drawerName, header.drawerBio);
                back.setEnabled(true);
            }

            /** 抽屉关闭后恢复系统返回行为。 */
            @Override public void onDrawerClosed(View view) {
                back.setEnabled(false);
            }
        });
    }

    /** 保持侧边栏与底部标签的选中状态一致，快捷工具不改变当前分页。 */
    private void bindDrawerPages() {
        var pager = binding.viewPager;
        var menu = binding.navigationView;
        menu.setCheckedItem(DRAWER_PAGES[pager.getCurrentItem()]);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            /** 响应滑动、标签点击和程序触发的页面切换。 */
            @Override public void onPageSelected(int position) {
                menu.setCheckedItem(DRAWER_PAGES[position]);
            }
        });
        menu.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            for (int page = 0; page < DRAWER_PAGES.length; page++) {
                if (DRAWER_PAGES[page] == id) {
                    pager.setCurrentItem(page, false);
                    binding.drawerLayout.closeDrawers();
                    return true;
                }
            }
            Class<?> destination;
            if (id == R.id.drawer_notes) destination = NotesActivity.class;
            else if (id == R.id.drawer_currency) destination = CurrencyActivity.class;
            else if (id == R.id.drawer_more) destination = MoreFeaturesActivity.class;
            else return false;
            binding.drawerLayout.closeDrawer(menu, false);
            startActivity(new Intent(this, destination));
            return true;
        });
    }

    /** 延续系统启动背景，在短暂展示后移除覆盖层。 */
    private void showLaunchLogo() {
        FrameLayout content = findViewById(android.R.id.content);
        View logo = new View(this);
        logo.setId(R.id.launch_logo);
        logo.setBackgroundResource(R.drawable.kepler_launch);
        logo.setClickable(true);
        content.addView(logo);
        logo.postDelayed(() -> content.removeView(logo), LAUNCH_LOGO_MS);
    }
}
