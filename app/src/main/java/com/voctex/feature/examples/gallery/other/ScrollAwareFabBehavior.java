package com.voctex.feature.examples.gallery.other;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.view.ViewCompat;
import androidx.interpolator.view.animation.FastOutLinearInInterpolator;
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

/** 根据嵌套垂直滚动方向自动隐藏或显示悬浮按钮，并防止动画重复触发。 */
public class ScrollAwareFabBehavior extends FloatingActionButton.Behavior {
    private boolean hiding;
    private boolean showing;

    public ScrollAwareFabBehavior(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public boolean onStartNestedScroll(@NonNull CoordinatorLayout coordinatorLayout,
                                       @NonNull FloatingActionButton child,
                                       @NonNull View directTargetChild,
                                       @NonNull View target,
                                       int axes,
                                       int type) {
        return (axes & ViewCompat.SCROLL_AXIS_VERTICAL) != 0
                || super.onStartNestedScroll(coordinatorLayout, child, directTargetChild, target, axes, type);
    }

    @Override
    public void onNestedScroll(@NonNull CoordinatorLayout coordinatorLayout,
                               @NonNull FloatingActionButton child,
                               @NonNull View target,
                               int dxConsumed, int dyConsumed,
                               int dxUnconsumed, int dyUnconsumed,
                               int type, @NonNull int[] consumed) {
        super.onNestedScroll(coordinatorLayout, child, target,
                dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, type, consumed);
        if (dyConsumed > 12 && child.getVisibility() == View.VISIBLE && !hiding) {
            animateHide(child);
        } else if (dyConsumed < -12 && child.getVisibility() != View.VISIBLE && !showing) {
            animateShow(child);
        }
    }

    private void animateShow(final View view) {
        view.animate().cancel();
        showing = true;
        hiding = false;
        view.setVisibility(View.VISIBLE);
        view.setAlpha(0f);
        view.setScaleX(0f);
        view.setScaleY(0f);
        view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(180)
                .setInterpolator(new LinearOutSlowInInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        showing = false;
                    }

                    @Override
                    public void onAnimationCancel(Animator animation) {
                        showing = false;
                    }
                });
    }

    private void animateHide(final View view) {
        view.animate().cancel();
        hiding = true;
        showing = false;
        view.animate()
                .scaleX(0f)
                .scaleY(0f)
                .alpha(0f)
                .setDuration(180)
                .setInterpolator(new FastOutLinearInInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    private boolean cancelled;

                    @Override
                    public void onAnimationCancel(Animator animation) {
                        cancelled = true;
                        hiding = false;
                    }

                    @Override
                    public void onAnimationEnd(Animator animation) {
                        hiding = false;
                        if (!cancelled) {
                            view.setVisibility(View.INVISIBLE);
                        }
                    }
                });
    }
}
