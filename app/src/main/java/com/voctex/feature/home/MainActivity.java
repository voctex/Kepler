package com.voctex.feature.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.tabs.TabLayoutMediator;
import com.voctex.R;
import com.voctex.core.ui.HomeNavigation;
import com.voctex.databinding.ActivityMainBinding;

/** 首页负责启动画面、底部导航和抽屉，分页内容交给各功能 Fragment。 */
public class MainActivity extends AppCompatActivity {
    private static final long LAUNCH_LOGO_MS = 800L;

    /** 安装首页绑定并恢复分页，仅在桌面首次打开时延续启动画面。 */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.AppBaseTheme_Main);
        super.onCreate(savedInstanceState);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.viewPager.setAdapter(new HomePagerAdapter(this));
        String[] titles = getResources().getStringArray(R.array.main_tab_texts);
        new TabLayoutMediator(binding.tabLayout, binding.viewPager, true, false,
                (tab, position) -> tab.setText(titles[position]).setIcon(HomePagerAdapter.icon(position))).attach();
        getSupportFragmentManager().setFragmentResultListener(HomeNavigation.OPEN_CALENDAR, this,
                (key, result) -> binding.viewPager.setCurrentItem(HomePagerAdapter.CALENDAR, false));
        bindDrawer(binding);
        if (savedInstanceState == null && Intent.ACTION_MAIN.equals(getIntent().getAction())
                && getIntent().hasCategory(Intent.CATEGORY_LAUNCHER)) {
            showLaunchLogo();
        }
    }

    /** 使用系统返回分发器优先关闭已打开的抽屉。 */
    private void bindDrawer(ActivityMainBinding binding) {
        var toolbar = binding.appbar.includeToolbar;
        toolbar.setTitle("Kepler");
        setSupportActionBar(toolbar);
        var drawer = binding.drawerLayout;
        var menu = binding.navigationView;
        drawer.setClipToPadding(false);
        if (menu.getChildCount() > 0) menu.getChildAt(0).setVerticalScrollBarEnabled(false);
        var toggle = new ActionBarDrawerToggle(this, drawer, toolbar, R.string.drawer_open, R.string.drawer_close);
        drawer.addDrawerListener(toggle);
        toggle.syncState();
        OnBackPressedCallback back = new OnBackPressedCallback(false) {
            /** 消费当前返回操作并收起菜单。 */
            @Override public void handleOnBackPressed() {
                drawer.closeDrawers();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, back);
        drawer.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            /** 抽屉展开后接管返回操作。 */
            @Override public void onDrawerOpened(View view) {
                back.setEnabled(true);
            }

            /** 抽屉关闭后恢复系统返回行为。 */
            @Override public void onDrawerClosed(View view) {
                back.setEnabled(false);
            }
        });
        menu.setNavigationItemSelectedListener(item -> {
            drawer.closeDrawers();
            return false;
        });
        menu.getHeaderView(0).setOnClickListener(v -> drawer.closeDrawers());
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
