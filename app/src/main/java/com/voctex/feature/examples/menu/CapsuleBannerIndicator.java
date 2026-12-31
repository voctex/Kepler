package com.voctex.feature.examples.menu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.voctex.banner.interfac.IBannerIndicator;

/**
 * 基于 Banner 2.1.0 {@link IBannerIndicator} 实现的跟手胶囊指示器。
 * 选中项展示为横向胶囊条，滑动过程中根据 {@code onPageScrolled} 实时插值胶囊长度与颜色。
 */
public final class CapsuleBannerIndicator extends View implements IBannerIndicator {
    private final Paint backdropPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF backdropRect = new RectF();
    private final RectF itemRect = new RectF();

    private final float dotSizePx;
    private final float selectedWidthPx;
    private final float gapPx;
    private final float padHorizontalPx;
    private final float padVerticalPx;

    @ColorInt
    private int lightColor = 0xFFFFFFFF;
    @ColorInt
    private int dimColor = 0x80FFFFFF;

    private int pageCount;
    private int selectedIndex;
    private int scrollPosition;
    private float scrollOffset;

    public CapsuleBannerIndicator(@NonNull Context context) {
        this(context, null);
    }

    public CapsuleBannerIndicator(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = context.getResources().getDisplayMetrics().density;
        dotSizePx = 6f * density;
        selectedWidthPx = 20f * density;
        gapPx = 6f * density;
        padHorizontalPx = 10f * density;
        padVerticalPx = 5f * density;
        backdropPaint.setColor(0x660B1229);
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
        scrollPosition = 0;
        scrollOffset = 0f;
        requestLayout();
        invalidate();
    }

    @Override
    public void onPageSelected(int position) {
        if (pageCount <= 0) {
            return;
        }
        selectedIndex = Math.max(0, Math.min(pageCount - 1, position));
        scrollPosition = selectedIndex;
        scrollOffset = 0f;
        invalidate();
    }

    @Override
    public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
        if (pageCount <= 1) {
            return;
        }
        scrollPosition = Math.max(0, Math.min(pageCount - 1, position));
        scrollOffset = Math.max(0f, Math.min(1f, positionOffset));
        invalidate();
    }

    @Override
    public void setIndicatorColor(@ColorInt int lightColor, @ColorInt int dimColor) {
        this.lightColor = lightColor;
        this.dimColor = dimColor;
        invalidate();
    }

    public int getPageCount() {
        return pageCount;
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public float getScrollOffset() {
        return scrollOffset;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (pageCount <= 0) {
            setMeasuredDimension(0, 0);
            return;
        }
        float contentWidth = selectedWidthPx
                + Math.max(0, pageCount - 1) * (dotSizePx + gapPx);
        int desiredWidth = Math.round(contentWidth + padHorizontalPx * 2f);
        int desiredHeight = Math.round(dotSizePx + padVerticalPx * 2f);
        setMeasuredDimension(
                resolveSize(desiredWidth, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec)
        );
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (pageCount <= 0) {
            return;
        }
        float height = getHeight();
        float width = getWidth();
        backdropRect.set(0f, 0f, width, height);
        canvas.drawRoundRect(backdropRect, height * 0.5f, height * 0.5f, backdropPaint);

        int current = scrollOffset > 0f ? scrollPosition : selectedIndex;
        int next = pageCount > 1 ? (current + 1) % pageCount : current;
        float top = (height - dotSizePx) * 0.5f;
        float bottom = top + dotSizePx;
        float radius = dotSizePx * 0.5f;
        float left = padHorizontalPx;

        for (int i = 0; i < pageCount; i++) {
            float weight;
            if (pageCount == 1) {
                weight = 1f;
            } else if (scrollOffset > 0f) {
                if (i == current) {
                    weight = 1f - scrollOffset;
                } else if (i == next) {
                    weight = scrollOffset;
                } else {
                    weight = 0f;
                }
            } else {
                weight = i == selectedIndex ? 1f : 0f;
            }

            float itemWidth = dotSizePx + (selectedWidthPx - dotSizePx) * weight;
            dotPaint.setColor(blendColors(dimColor, lightColor, weight));
            itemRect.set(left, top, left + itemWidth, bottom);
            canvas.drawRoundRect(itemRect, radius, radius, dotPaint);
            left += itemWidth + gapPx;
        }
    }

    @ColorInt
    private static int blendColors(@ColorInt int from, @ColorInt int to, float ratio) {
        float t = Math.max(0f, Math.min(1f, ratio));
        int a = Math.round(((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
        int r = Math.round(((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t);
        int g = Math.round(((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
