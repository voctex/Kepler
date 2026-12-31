package com.voctex.feature.examples.gallery.view;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Window;

import androidx.annotation.ColorInt;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.palette.graphics.Palette;
import androidx.viewpager.widget.ViewPager;

import com.voctex.R;
import com.voctex.core.ui.DemoActivity;
import com.voctex.databinding.ActivityLayoutGalleryBinding;
import com.voctex.feature.examples.gallery.adapter.GalleryPagerAdapter;

/** 列表布局与 Toolbar+TabLayout 联动示例：展示线性、网格与瀑布流布局及平滑主题取色过渡。 */
public class LayoutGalleryActivity extends DemoActivity {
    private ActivityLayoutGalleryBinding binding;
    private GalleryPagerAdapter pagerAdapter;
    private ValueAnimator colorAnimator;
    @ColorInt private int currentBarColor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLayoutGalleryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        currentBarColor = ContextCompat.getColor(this, R.color.colorPrimary);
        initView();
    }

    @Override
    protected void onDestroy() {
        if (colorAnimator != null) {
            colorAnimator.cancel();
            colorAnimator = null;
        }
        super.onDestroy();
    }

    private void initView() {
        setSupportActionBar(binding.tablayoutToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.category_toolbar);
        }
        binding.tablayoutToolbar.setNavigationOnClickListener(v -> finish());

        pagerAdapter = new GalleryPagerAdapter(getSupportFragmentManager());
        pagerAdapter.addFragment(LinearListFragment.newInstance(), getString(R.string.gallery_tab_linear));
        pagerAdapter.addFragment(GridListFragment.newInstance(), getString(R.string.gallery_tab_grid));
        pagerAdapter.addFragment(StaggeredListFragment.newInstance(), getString(R.string.gallery_tab_staggered));
        binding.tablayoutViewpager.setAdapter(pagerAdapter);
        binding.tablayoutViewpager.setOffscreenPageLimit(2);
        binding.tablayoutTabs.setupWithViewPager(binding.tablayoutViewpager);

        binding.tablayoutViewpager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                updateTopBarPalette(position);
            }
        });
        updateTopBarPalette(0);
    }

    /** 使用降采样位图异步提取色调，失败时安全回退至主题主色，并保持白色标题的高对比度。 */
    private void updateTopBarPalette(int position) {
        int resId = PalettePageFragment.getBackgroundBitmapPosition(position);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 4;
        Bitmap bitmap = BitmapFactory.decodeResource(getResources(), resId, options);
        if (bitmap == null) {
            animateBarColor(ContextCompat.getColor(this, R.color.colorPrimary));
            return;
        }
        Palette.from(bitmap).generate(palette -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            int fallback = ContextCompat.getColor(this, R.color.colorPrimary);
            int extracted = fallback;
            if (palette != null) {
                Palette.Swatch swatch = palette.getDarkVibrantSwatch();
                if (swatch == null) swatch = palette.getVibrantSwatch();
                if (swatch == null) swatch = palette.getDarkMutedSwatch();
                if (swatch == null) swatch = palette.getDominantSwatch();
                if (swatch != null) {
                    extracted = ensureReadableDarkTone(swatch.getRgb());
                }
            }
            animateBarColor(extracted);
        });
    }

    /** 将过亮的颜色适当压暗，确保白色标题与白色标签文字在顶部栏始终清晰可读。 */
    @ColorInt
    private int ensureReadableDarkTone(@ColorInt int color) {
        double luminance = ColorUtils.calculateLuminance(color);
        if (luminance > 0.25) {
            return ColorUtils.blendARGB(color, Color.parseColor("#0F1D3A"), 0.45f);
        }
        return color;
    }

    /** 平滑过渡 AppBar 与状态栏背景色。 */
    private void animateBarColor(@ColorInt int targetColor) {
        if (targetColor == currentBarColor) {
            applyBarColor(targetColor);
            return;
        }
        if (colorAnimator != null) {
            colorAnimator.cancel();
        }
        int startColor = currentBarColor;
        colorAnimator = ValueAnimator.ofArgb(startColor, targetColor);
        colorAnimator.setDuration(240);
        colorAnimator.addUpdateListener(anim -> {
            int value = (int) anim.getAnimatedValue();
            currentBarColor = value;
            applyBarColor(value);
        });
        colorAnimator.start();
    }

    private void applyBarColor(@ColorInt int color) {
        binding.tablayoutAppbar.setBackgroundColor(color);
        Window window = getWindow();
        if (window != null) {
            window.setStatusBarColor(darken(color, 0.14f));
        }
    }

    @ColorInt
    private static int darken(@ColorInt int color, float ratio) {
        return ColorUtils.blendARGB(color, Color.BLACK, ratio);
    }
}
