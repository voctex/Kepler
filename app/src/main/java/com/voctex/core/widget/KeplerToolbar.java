package com.voctex.core.widget;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;

import androidx.activity.ComponentActivity;
import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.voctex.R;

/**
 * 全局统一工具栏控件：
 * 1. 自动提供清晰矢量返回箭头并接入 OnBackPressedDispatcher / finish()；
 * 2. 内置可选右侧高亮操作按钮（kt_actionText / setActionText / setOnActionClickListener）；
 * 3. 默认不篡改 Window 与 fitsSystemWindows，安全兼容普通页面及 CollapsingToolbarLayout；
 *    需要沉浸透明状态栏时可通过 kt_immersive="true" 按需开启。
 */
public class KeplerToolbar extends Toolbar {
    private static final int DEFAULT_ACTION_COLOR = 0xFF77F5E7;

    private boolean showBack = true;
    private boolean immersive;
    @ColorInt private int actionTextColor = DEFAULT_ACTION_COLOR;
    @ColorInt private int titleColor = Color.WHITE;
    @Nullable private Button actionButton;
    @Nullable private OnClickListener backClickListener;

    /** 使用当前上下文创建应用工具栏。 */
    public KeplerToolbar(@NonNull Context context) {
        this(context, null);
    }

    /** 根据布局属性创建应用工具栏。 */
    public KeplerToolbar(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, androidx.appcompat.R.attr.toolbarStyle);
    }

    /** 使用布局属性和主题默认样式初始化应用工具栏。 */
    public KeplerToolbar(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs, defStyleAttr);
    }

    private void init(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        CharSequence initialActionText = null;
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.KeplerToolbar, defStyleAttr, 0);
            try {
                showBack = a.getBoolean(R.styleable.KeplerToolbar_kt_showBack, true);
                immersive = a.getBoolean(R.styleable.KeplerToolbar_kt_immersive, false);
                actionTextColor = a.getColor(R.styleable.KeplerToolbar_kt_actionTextColor, DEFAULT_ACTION_COLOR);
                titleColor = a.getColor(R.styleable.KeplerToolbar_kt_titleColor, Color.WHITE);
                initialActionText = a.getText(R.styleable.KeplerToolbar_kt_actionText);
            } finally {
                a.recycle();
            }
        }

        setTitleTextColor(titleColor);
        if (showBack) {
            if (getNavigationIcon() == null) {
                setNavigationIcon(R.drawable.ic_kepler_back);
            }
            if (TextUtils.isEmpty(getNavigationContentDescription())) {
                setNavigationContentDescription(R.string.notes_back);
            }
        }
        bindDefaultNavigationClick();

        if (!TextUtils.isEmpty(initialActionText)) {
            setActionText(initialActionText);
        }

        if (immersive) {
            applyImmersiveStatusBar();
        }
    }

    /** 默认将导航按钮委托给宿主 Activity 的返回分发器，兼容草稿确认与历史回退。 */
    private void bindDefaultNavigationClick() {
        super.setNavigationOnClickListener(v -> {
            if (backClickListener != null) {
                backClickListener.onClick(v);
                return;
            }
            Activity activity = findActivity(getContext());
            if (activity instanceof ComponentActivity componentActivity) {
                componentActivity.getOnBackPressedDispatcher().onBackPressed();
            } else if (activity != null) {
                activity.finish();
            }
        });
    }

    /** 仅当显式声明 kt_immersive="true" 时启用透明状态栏与系统栏内边距。 */
    private void applyImmersiveStatusBar() {
        Activity activity = findActivity(getContext());
        if (activity != null) {
            Window window = activity.getWindow();
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false);
                window.setStatusBarColor(Color.TRANSPARENT);
                WindowInsetsControllerCompat controller =
                        WindowCompat.getInsetsController(window, window.getDecorView());
                controller.setAppearanceLightStatusBars(false);
            }
        }
        setFitsSystemWindows(true);
    }

    /** 设置返回按钮点击回调，覆盖默认的 Activity 返回行为。 */
    @Override
    public void setNavigationOnClickListener(@Nullable OnClickListener listener) {
        this.backClickListener = listener;
        super.setNavigationOnClickListener(listener);
    }

    /** 语义化别名：设置返回按钮点击回调。 */
    public void setOnBackClickListener(@Nullable OnClickListener listener) {
        setNavigationOnClickListener(listener);
    }

    /** 触发一次返回按钮点击（与用户点击左上角箭头行为一致）。 */
    public void performBackClick() {
        if (backClickListener != null) {
            backClickListener.onClick(this);
            return;
        }
        Activity activity = findActivity(getContext());
        if (activity instanceof ComponentActivity componentActivity) {
            componentActivity.getOnBackPressedDispatcher().onBackPressed();
        } else if (activity != null) {
            activity.finish();
        }
    }

    /** 动态控制左上角返回图标的显示与隐藏。 */
    public void setBackVisible(boolean visible) {
        this.showBack = visible;
        if (visible) {
            if (getNavigationIcon() == null) {
                setNavigationIcon(R.drawable.ic_kepler_back);
            }
            if (TextUtils.isEmpty(getNavigationContentDescription())) {
                setNavigationContentDescription(R.string.notes_back);
            }
        } else {
            setNavigationIcon(null);
        }
    }

    /** 替换左上角返回图标资源。 */
    public void setBackIcon(@DrawableRes int iconRes) {
        setNavigationIcon(iconRes);
    }

    /** 设置右侧内置操作按钮文案；传入空值时自动隐藏按钮。 */
    public void setActionText(@StringRes int textRes) {
        setActionText(getContext().getString(textRes));
    }

    /** 设置右侧内置操作按钮文案；传入空值时自动隐藏按钮。 */
    public void setActionText(@Nullable CharSequence text) {
        if (TextUtils.isEmpty(text)) {
            if (actionButton != null) {
                actionButton.setText("");
                actionButton.setVisibility(View.GONE);
            }
            return;
        }
        Button btn = ensureActionButton();
        btn.setText(text);
        btn.setVisibility(View.VISIBLE);
    }

    /** 设置右侧内置操作按钮文字颜色。 */
    public void setActionTextColor(@ColorInt int color) {
        this.actionTextColor = color;
        if (actionButton != null) {
            actionButton.setTextColor(color);
        }
    }

    /** 控制右侧内置操作按钮可见性。 */
    public void setActionVisible(boolean visible) {
        if (actionButton != null) {
            actionButton.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    /** 控制右侧内置操作按钮可用状态。 */
    public void setActionEnabled(boolean enabled) {
        if (actionButton != null) {
            actionButton.setEnabled(enabled);
            actionButton.setAlpha(enabled ? 1f : 0.45f);
        }
    }

    /** 绑定右侧内置操作按钮点击事件。 */
    public void setOnActionClickListener(@Nullable OnClickListener listener) {
        ensureActionButton().setOnClickListener(listener);
    }

    /** 获取或创建右侧内置操作按钮，便于附加自定义样式或测试交互。 */
    @NonNull
    public Button getActionButton() {
        return ensureActionButton();
    }

    @NonNull
    private Button ensureActionButton() {
        if (actionButton != null) {
            return actionButton;
        }
        Button btn = new Button(getContext());
        btn.setAllCaps(false);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setTextColor(actionTextColor);
        int minHeight = dp(48);
        int paddingH = dp(12);
        btn.setMinHeight(minHeight);
        btn.setMinWidth(minHeight);
        btn.setPadding(paddingH, 0, paddingH, 0);
        TypedValue ripple = new TypedValue();
        if (getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
            btn.setBackgroundResource(ripple.resourceId);
        } else {
            btn.setBackgroundColor(Color.TRANSPARENT);
        }
        LayoutParams lp = new LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL);
        lp.setMarginEnd(dp(4));
        addView(btn, lp);
        actionButton = btn;
        return btn;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** 沿 ContextWrapper 链安全解析宿主 Activity，兼容 AppCompat 多层主题包装。 */
    @Nullable
    private static Activity findActivity(@Nullable Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            Context base = ((ContextWrapper) context).getBaseContext();
            if (base == context) {
                break;
            }
            context = base;
        }
        return null;
    }
}
