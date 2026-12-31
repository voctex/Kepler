package com.voctex.feature.examples.menu;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;

import com.voctex.banner.interfac.IBannerIndicator;

import java.util.Locale;

/**
 * 基于 Banner 2.1.0 {@link IBannerIndicator} 实现的数字页码角标指示器（例如 {@code 1 / 5}）。
 */
public final class BadgeBannerIndicator extends AppCompatTextView implements IBannerIndicator {
    private int pageCount;
    private int selectedIndex;

    public BadgeBannerIndicator(@NonNull Context context) {
        this(context, null);
    }

    public BadgeBannerIndicator(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = context.getResources().getDisplayMetrics().density;
        int padH = Math.round(10f * density);
        int padV = Math.round(4f * density);
        setPadding(padH, padV, padH, padV);
        setGravity(Gravity.CENTER);
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        setTypeface(Typeface.DEFAULT_BOLD);
        setTextColor(0xFFFFFFFF);

        GradientDrawable background = new GradientDrawable();
        background.setColor(0x990B1229);
        background.setCornerRadius(14f * density);
        setBackground(background);
    }

    /** 创建位于轮播右下角、带标准边距的布局参数。 */
    @NonNull
    public static FrameLayout.LayoutParams createCornerLayoutParams(@NonNull Context context) {
        int margin = Math.round(12f * context.getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END
        );
        params.setMargins(margin, margin, margin, margin);
        return params;
    }

    @NonNull
    @Override
    public View getIndicatorView() {
        return this;
    }

    @Override
    public void onPageCountChanged(int count) {
        pageCount = Math.max(0, count);
        selectedIndex = 0;
        renderLabel();
    }

    @Override
    public void onPageSelected(int position) {
        if (pageCount <= 0) {
            return;
        }
        selectedIndex = Math.max(0, Math.min(pageCount - 1, position));
        renderLabel();
    }

    @Override
    public void setIndicatorColor(@ColorInt int lightColor, @ColorInt int dimColor) {
        setTextColor(lightColor);
    }

    private void renderLabel() {
        if (pageCount <= 0) {
            setText("");
            return;
        }
        setText(String.format(Locale.US, "%d / %d", selectedIndex + 1, pageCount));
    }
}
