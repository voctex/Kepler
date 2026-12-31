package com.voctex.feature.examples.tabs;

import android.os.Bundle;

import androidx.core.content.ContextCompat;

import com.voctex.R;
import com.voctex.core.ui.DemoActivity;
import com.voctex.core.widget.slidetab.SlideTabItem;
import com.voctex.core.widget.slidetab.SlideTabView;
import com.voctex.databinding.ActivitySlidingTabsBinding;

import java.util.ArrayList;
import java.util.List;

/** SlideTabView 滑动标签示例：支持平滑圆角滑块、暗黑主题适配与升降序联动重排。 */
public class SlidingTabsActivity extends DemoActivity {
    private ActivitySlidingTabsBinding binding;
    private final SlidePageFragment[] fragments = new SlidePageFragment[4];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySlidingTabsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        initView();
    }

    private void initView() {
        setSupportActionBar(binding.slidetabToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.category_tabs);
        }
        binding.slidetabToolbar.setNavigationOnClickListener(v -> finish());

        int[] titleRes = {
                R.string.slidetab_tab_distance,
                R.string.slidetab_tab_price,
                R.string.slidetab_tab_popular,
                R.string.slidetab_tab_rating
        };
        List<SlideTabItem> tabItems = new ArrayList<>(titleRes.length);
        for (int i = 0; i < titleRes.length; i++) {
            fragments[i] = SlidePageFragment.newInstance(i);
            SlideTabItem item = new SlideTabItem();
            item.setText(getString(titleRes[i]));
            item.setFragment(fragments[i]);
            tabItems.add(item);
        }

        SlideTabView slideTabView = binding.showSlidetab;
        slideTabView.initAll(tabItems, getSupportFragmentManager());
        slideTabView.setTopLayoutHeight(48);
        slideTabView.setTitleTextSize(15);
        int activeColor = ContextCompat.getColor(this, R.color.home_active);
        int mutedColor = ContextCompat.getColor(this, R.color.home_muted);
        slideTabView.setLineColor(activeColor);
        slideTabView.setSeleteTextColor(activeColor);
        slideTabView.setTitleTextColor(mutedColor);
        slideTabView.setCanSlideForTabLine(true);
        slideTabView.setOrderViewVisible(true);
        slideTabView.setOnOrderChangeListener((clickItem, orderStatus) -> {
            if (clickItem >= 0 && clickItem < fragments.length && fragments[clickItem] != null) {
                fragments[clickItem].setOrderStatus(orderStatus);
            }
        });

        binding.slidetabSortToggle.setOnClickListener(v -> {
            boolean nextVisible = !slideTabView.isOrderViewVisible();
            slideTabView.setOrderViewVisible(nextVisible);
            binding.slidetabSortToggle.setAlpha(nextVisible ? 1f : 0.65f);
        });
    }
}
