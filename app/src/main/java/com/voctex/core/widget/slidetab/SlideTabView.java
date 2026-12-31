package com.voctex.core.widget.slidetab;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils.TruncateAt;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.ImageView.ScaleType;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;
import androidx.viewpager.widget.ViewPager;
import androidx.viewpager.widget.ViewPager.OnPageChangeListener;

import com.voctex.R;

import java.util.ArrayList;
import java.util.List;

/** 带平滑圆角滑块与可选升降序切换的滑动标签分页控件，支持日夜间主题与动态宽度适配。 */
public class SlideTabView extends LinearLayout {
    private static final float INDICATOR_WIDTH_RATIO = 0.56f;

    private List<SlideTabItem> mList = new ArrayList<>();
    private final SparseArray<LinearLayout> titleVArr = new SparseArray<>();
    private final SparseArray<View> lineVArr = new SparseArray<>();

    private LinearLayout topLayout;
    private View mTopLine;
    private GradientDrawable indicatorDrawable;
    private NoScrollViewPager vPager;

    private int currentIndex;
    private int seleteTextColor;
    private int titleTextColor;
    private boolean canSlideForTabLine = true;
    private boolean orderVisible;

    private FragAcPagerChange fragAcPagerChange;
    private OnOrderChangeListener onOrderChangeListener;
    private OnItemChangeListener onItemChangeListener;

    public SlideTabView(Context mContext, List<SlideTabItem> mList, FragmentManager fragmentManager) {
        super(mContext);
        initDefaults();
        initAll(mList, fragmentManager);
    }

    public SlideTabView(Context context) {
        super(context);
        initDefaults();
    }

    public SlideTabView(Context mContext, AttributeSet attr) {
        super(mContext, attr);
        initDefaults();
    }

    public SlideTabView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initDefaults();
    }

    private void initDefaults() {
        setOrientation(LinearLayout.VERTICAL);
        seleteTextColor = ContextCompat.getColor(getContext(), R.color.home_active);
        titleTextColor = ContextCompat.getColor(getContext(), R.color.home_muted);
    }

    public NoScrollViewPager getvPager() {
        return vPager;
    }

    public void setCanSlideForTabLine(boolean canSlideForTabLine) {
        this.canSlideForTabLine = canSlideForTabLine;
    }

    /** 根据传入的标签项列表初始化顶部导航栏、圆角指示条和 ViewPager。 */
    public void initAll(@Nullable List<SlideTabItem> items, FragmentManager fragmentManager) {
        removeAllViews();
        titleVArr.clear();
        lineVArr.clear();
        currentIndex = 0;

        this.mList = items == null ? new ArrayList<>() : new ArrayList<>(items);
        if (this.mList.isEmpty()) {
            return;
        }

        initView();
        topLayout = buildTitleView();
        updateIndicatorMetrics(getMeasuredOrScreenWidth());
        initViewPager(fragmentManager);

        addView(topLayout, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        addView(vPager);
    }

    /** 设置头部视图与滑动视图中间的附加视图。 */
    public void setNeckView(View v) {
        addView(v, 1);
        addView(buildDividerView(), 2);
    }

    private void initView() {
        LayoutParams pagerParams = new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f);
        vPager = new NoScrollViewPager(getContext());
        vPager.setLayoutParams(pagerParams);
        vPager.setId(R.id.st_viewpager);

        int cursorHeight = Math.max(dip2px(getContext(), 3f),
                getResources().getDimensionPixelSize(R.dimen.st_title_cursor));
        indicatorDrawable = new GradientDrawable();
        indicatorDrawable.setColor(seleteTextColor);
        indicatorDrawable.setCornerRadius(cursorHeight / 2f);

        mTopLine = new View(getContext());
        mTopLine.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, cursorHeight));
        mTopLine.setBackground(indicatorDrawable);
    }

    private LinearLayout buildTitleView() {
        LinearLayout titleRow = new LinearLayout(getContext());
        titleRow.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        int itemRipple = resolveSelectableItemBackground();
        int textPadding = (int) getResources().getDimension(R.dimen.st_title_padding);
        int iconGap = dip2px(getContext(), 4f);
        int divideWidth = Math.max(1, dip2px(getContext(), 1f));
        int divideHeight = dip2px(getContext(), 16f);
        int divideColor = ContextCompat.getColor(getContext(), R.color.home_canvas);

        LayoutParams itemParams = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f);
        for (int i = 0; i < mList.size(); i++) {
            if (i > 0) {
                View divider = new View(getContext());
                divider.setBackgroundColor(divideColor);
                titleRow.addView(divider, divideWidth, divideHeight);
                lineVArr.put(i - 1, divider);
            }

            LinearLayout titleItemLayout = new LinearLayout(getContext());
            titleItemLayout.setLayoutParams(itemParams);
            titleItemLayout.setOrientation(LinearLayout.HORIZONTAL);
            titleItemLayout.setGravity(Gravity.CENTER);
            titleItemLayout.setMinimumHeight(dip2px(getContext(), 48f));
            if (itemRipple != 0) {
                titleItemLayout.setBackgroundResource(itemRipple);
            }

            TextView textView = new TextView(getContext());
            textView.setText(mList.get(i).getText());
            textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            textView.setSingleLine();
            textView.setGravity(Gravity.CENTER);
            textView.setPadding(0, textPadding, 0, textPadding);
            textView.setEllipsize(TruncateAt.END);

            ImageView orderIcon = new ImageView(getContext());
            orderIcon.setScaleType(ScaleType.CENTER_INSIDE);
            orderIcon.setVisibility(orderVisible ? View.VISIBLE : View.GONE);
            LayoutParams iconParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            iconParams.setMarginStart(iconGap);

            if (i == 0) {
                orderIcon.setImageResource(R.mipmap.st_shelves_sort_up);
                orderIcon.setTag(OnOrderChangeListener.ORDER_STATUS_ASC);
                textView.setTextColor(seleteTextColor);
                textView.setTypeface(null, Typeface.BOLD);
            } else {
                orderIcon.setImageResource(R.mipmap.st_shelves_sort_default);
                orderIcon.setTag(OnOrderChangeListener.ORDER_STATUS_NO);
                textView.setTextColor(titleTextColor);
                textView.setTypeface(null, Typeface.NORMAL);
            }

            titleItemLayout.addView(textView, LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            titleItemLayout.addView(orderIcon, iconParams);
            titleItemLayout.setOnClickListener(new OnTabClick(i));
            titleVArr.put(i, titleItemLayout);
            titleRow.addView(titleItemLayout);
        }

        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(ContextCompat.getColor(getContext(), R.color.home_surface));
        header.addView(titleRow, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        header.addView(mTopLine);
        header.addView(buildDividerView(), LayoutParams.MATCH_PARENT,
                Math.max(1, getResources().getDimensionPixelSize(R.dimen.st_divide_line)));
        return header;
    }

    private View buildDividerView() {
        View line = new View(getContext());
        line.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT,
                Math.max(1, getResources().getDimensionPixelSize(R.dimen.st_divide_line))));
        line.setBackgroundColor(ContextCompat.getColor(getContext(), R.color.home_canvas));
        return line;
    }

    private int resolveSelectableItemBackground() {
        TypedValue outValue = new TypedValue();
        boolean resolved = getContext().getTheme()
                .resolveAttribute(android.R.attr.selectableItemBackground, outValue, true);
        return resolved ? outValue.resourceId : 0;
    }

    private class OnTabClick implements OnClickListener {
        private final int index;

        OnTabClick(int index) {
            this.index = index;
        }

        @Override
        public void onClick(View v) {
            if (vPager == null) {
                return;
            }
            int currentItem = vPager.getCurrentItem();
            if (orderVisible) {
                ImageView afterView = getOrderIcon(index);
                int beforeStatus = afterView.getTag() instanceof Integer
                        ? (Integer) afterView.getTag() : OnOrderChangeListener.ORDER_STATUS_NO;
                if (index == currentItem) {
                    int nextStatus = beforeStatus == OnOrderChangeListener.ORDER_STATUS_ASC
                            ? OnOrderChangeListener.ORDER_STATUS_DESC
                            : OnOrderChangeListener.ORDER_STATUS_ASC;
                    applyOrderIcon(afterView, nextStatus);
                    if (onOrderChangeListener != null) {
                        onOrderChangeListener.onOrderChange(index, nextStatus);
                    }
                    return;
                }
            }
            vPager.setCurrentItem(index, true);
        }
    }

    private void initViewPager(FragmentManager fragmentManager) {
        FragmentPagerAdapter adapter = new FragmentPagerAdapter(
                fragmentManager, FragmentPagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {
            @Override
            public int getCount() {
                return mList.size();
            }

            @NonNull
            @Override
            public Fragment getItem(int position) {
                return mList.get(position).getFragment();
            }
        };
        vPager.setAdapter(adapter);
        vPager.setCurrentItem(0);
        vPager.setOffscreenPageLimit(Math.max(1, mList.size() - 1));
        vPager.addOnPageChangeListener(new MyOnPageChange());
    }

    /** 监听页面切换并实时同步圆角滑块位置与文字高亮态。 */
    public class MyOnPageChange implements OnPageChangeListener {
        @Override
        public void onPageScrollStateChanged(int state) {
            if (fragAcPagerChange != null) {
                fragAcPagerChange.onPageScrollStateChanged(state);
            }
        }

        @Override
        public void onPageScrolled(int position, float offset, int offsetPixels) {
            if (canSlideForTabLine && mTopLine != null && !mList.isEmpty()) {
                positionIndicator(position + offset);
            }
            if (fragAcPagerChange != null) {
                fragAcPagerChange.onPageScrolled(position, offset, offsetPixels);
            }
        }

        @Override
        public void onPageSelected(int position) {
            updateTabSelection(position);
            if (!canSlideForTabLine && mTopLine != null) {
                positionIndicator(position);
            }
            if (orderVisible && currentIndex != position) {
                ImageView previous = getOrderIcon(currentIndex);
                applyOrderIcon(previous, OnOrderChangeListener.ORDER_STATUS_NO);
                ImageView next = getOrderIcon(position);
                int status = next.getTag() instanceof Integer
                        ? (Integer) next.getTag() : OnOrderChangeListener.ORDER_STATUS_NO;
                if (status == OnOrderChangeListener.ORDER_STATUS_NO) {
                    status = OnOrderChangeListener.ORDER_STATUS_ASC;
                }
                applyOrderIcon(next, status);
            }
            currentIndex = position;
            if (fragAcPagerChange != null) {
                fragAcPagerChange.onPageSelected(position);
            }
            if (onItemChangeListener != null) {
                onItemChangeListener.currentItem(position);
            }
        }
    }

    public void setOnPageChangeListener(MyOnPageChange myOnPageChange) {
        if (vPager != null) {
            vPager.addOnPageChangeListener(myOnPageChange);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && w != oldw && !mList.isEmpty()) {
            updateIndicatorMetrics(w);
        }
    }

    private int getMeasuredOrScreenWidth() {
        int width = getWidth();
        if (width <= 0) {
            width = getResources().getDisplayMetrics().widthPixels;
        }
        return width;
    }

    private void updateIndicatorMetrics(int totalWidth) {
        if (mTopLine == null || mList.isEmpty() || totalWidth <= 0) {
            return;
        }
        float tabWidth = totalWidth / (float) mList.size();
        int indicatorWidth = Math.max(dip2px(getContext(), 20f), Math.round(tabWidth * INDICATOR_WIDTH_RATIO));
        LayoutParams lp = (LayoutParams) mTopLine.getLayoutParams();
        if (lp.width != indicatorWidth) {
            lp.width = indicatorWidth;
            mTopLine.setLayoutParams(lp);
        }
        positionIndicator(currentIndex, totalWidth, indicatorWidth);
    }

    private void positionIndicator(float positionFraction) {
        int totalWidth = getMeasuredOrScreenWidth();
        int indicatorWidth = mTopLine.getLayoutParams().width;
        positionIndicator(positionFraction, totalWidth, indicatorWidth);
    }

    private void positionIndicator(float positionFraction, int totalWidth, int indicatorWidth) {
        if (mTopLine == null || mList.isEmpty() || totalWidth <= 0) {
            return;
        }
        float tabWidth = totalWidth / (float) mList.size();
        float inset = (tabWidth - indicatorWidth) / 2f;
        mTopLine.setTranslationX(positionFraction * tabWidth + inset);
    }

    private void updateTabSelection(int selectedPosition) {
        for (int i = 0; i < titleVArr.size(); i++) {
            TextView tv = getTitleTextView(i);
            boolean active = i == selectedPosition;
            tv.setTextColor(active ? seleteTextColor : titleTextColor);
            tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    private TextView getTitleTextView(int index) {
        return (TextView) titleVArr.get(index).getChildAt(0);
    }

    private ImageView getOrderIcon(int index) {
        return (ImageView) titleVArr.get(index).getChildAt(1);
    }

    private void applyOrderIcon(ImageView icon, int status) {
        icon.setTag(status);
        switch (status) {
            case OnOrderChangeListener.ORDER_STATUS_ASC -> icon.setImageResource(R.mipmap.st_shelves_sort_up);
            case OnOrderChangeListener.ORDER_STATUS_DESC -> icon.setImageResource(R.mipmap.st_shelves_sort_down);
            default -> icon.setImageResource(R.mipmap.st_shelves_sort_default);
        }
    }

    /** 显示头部排序小图标。 */
    public void setOrderViewVisiable() {
        setOrderViewVisible(true);
    }

    /** 切换头部排序小图标显示状态。 */
    public void setOrderViewVisible(boolean visible) {
        this.orderVisible = visible;
        for (int i = 0; i < titleVArr.size(); i++) {
            getOrderIcon(i).setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    public boolean isOrderViewVisible() {
        return orderVisible;
    }

    /** 设置当前控件是否可操作。 */
    public void setOperateStatus(boolean flag) {
        for (int i = 0; i < titleVArr.size(); i++) {
            titleVArr.get(i).setOnClickListener(flag ? new OnTabClick(i) : null);
        }
        if (vPager != null) {
            vPager.setNoScroll(flag);
        }
    }

    public void setTitleText(int position, String text) {
        if (position >= 0 && position < titleVArr.size()) {
            getTitleTextView(position).setText(text);
        }
    }

    /** 设置滑动指示条颜色。 */
    public void setLineColor(int color) {
        if (indicatorDrawable != null) {
            indicatorDrawable.setColor(color);
        } else if (mTopLine != null) {
            mTopLine.setBackgroundColor(color);
        }
    }

    /** 隐藏头部文本之间的竖向分隔线。 */
    public void setTopDivideHide() {
        for (int i = 0; i < lineVArr.size(); i++) {
            lineVArr.get(i).setVisibility(View.GONE);
        }
    }

    /** 设置头部标签栏高度（单位：dp）。 */
    public void setTopLayoutHeight(int heightDp) {
        if (topLayout == null || topLayout.getChildCount() == 0) {
            return;
        }
        View titleRow = topLayout.getChildAt(0);
        LayoutParams params = (LayoutParams) titleRow.getLayoutParams();
        params.height = dip2px(getContext(), heightDp);
        titleRow.setLayoutParams(params);
    }

    public void setTitlePadding(int l, int t, int r, int b) {
        for (int i = 0; i < titleVArr.size(); i++) {
            getTitleTextView(i).setPadding(
                    dip2px(getContext(), l), dip2px(getContext(), t),
                    dip2px(getContext(), r), dip2px(getContext(), b));
        }
    }

    /** 设置选中标签文字颜色。 */
    public void setSeleteTextColor(int color) {
        this.seleteTextColor = color;
        updateTabSelection(currentIndex);
    }

    /** 设置未选中标签文字颜色。 */
    public void setTitleTextColor(int color) {
        this.titleTextColor = color;
        updateTabSelection(currentIndex);
    }

    public void setTitleTextSize(int sizeSp) {
        for (int i = 0; i < titleVArr.size(); i++) {
            getTitleTextView(i).setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        }
    }

    public void setTopLayoutShow(boolean flag) {
        if (topLayout != null) {
            topLayout.setVisibility(flag ? View.VISIBLE : View.GONE);
        }
    }

    public void setTopBackgroud(int resId) {
        if (topLayout != null) {
            topLayout.setBackgroundResource(resId);
        }
    }

    public void setTopBackgroundColor(int color) {
        if (topLayout != null) {
            topLayout.setBackgroundColor(color);
        }
    }

    public interface FragAcPagerChange {
        void onPageScrollStateChanged(int state);

        void onPageScrolled(int position, float offset, int offsetPixels);

        void onPageSelected(int position);
    }

    public void setFragAcPagerChange(FragAcPagerChange fragAcPagerChange) {
        this.fragAcPagerChange = fragAcPagerChange;
    }

    /** 头部升降序监听接口。 */
    public interface OnOrderChangeListener {
        int ORDER_STATUS_ASC = 1234567;
        int ORDER_STATUS_DESC = 7654321;
        int ORDER_STATUS_NO = 3333333;

        void onOrderChange(int clickItem, int orderStatus);
    }

    public void setOnOrderChangeListener(OnOrderChangeListener onOrderChangeListener) {
        this.onOrderChangeListener = onOrderChangeListener;
    }

    public interface OnItemChangeListener {
        void currentItem(int index);
    }

    public void setOnItemChangeListener(OnItemChangeListener onItemChangeListener) {
        this.onItemChangeListener = onItemChangeListener;
    }

    @SuppressLint("ClickableViewAccessibility")
    public static class NoScrollViewPager extends ViewPager {
        private boolean noScroll = true;

        public NoScrollViewPager(Context context, AttributeSet attrs) {
            super(context, attrs);
        }

        public NoScrollViewPager(Context context) {
            super(context);
        }

        public void setNoScroll(boolean noScroll) {
            this.noScroll = noScroll;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            return noScroll && super.onTouchEvent(event);
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent event) {
            return noScroll && super.onInterceptTouchEvent(event);
        }
    }

    private static int dip2px(Context context, float dipValue) {
        float scale = context.getResources().getDisplayMetrics().density;
        return (int) (dipValue * scale + 0.5f);
    }
}
