package com.voctex.core.widget;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.os.Build;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import android.util.AttributeSet;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import com.voctex.R;

/**
 * Created by mac_xihao on 17/7/6.
 *
 */
public class KeplerToolbar extends Toolbar {

    /** 使用当前上下文创建应用工具栏。 */
    public KeplerToolbar(Context context) {
        super(context);
        initView();
    }

    /** 根据布局属性创建应用工具栏。 */
    public KeplerToolbar(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        initView();
    }

    /** 使用布局属性和主题的默认样式初始化应用工具栏。 */
    public KeplerToolbar(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initView();
    }

    private void initView() {
        setNavigationIcon(R.drawable.selector_ic_back);
        setTitle(R.string.app_name);
        setTitleTextColor(getResources().getColor(R.color.white));

        // Toolbar inflation may stack a theme overlay on top of AppCompat's wrapper.
        Activity activity = findActivity(getContext());
        if (activity == null) return;
        setNavigationOnClickListener(v -> activity.finish());
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) return;

        Window window = activity.getWindow();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.TRANSPARENT);
        }
        setFitsSystemWindows(true);
    }

    @Nullable
    private static Activity findActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) return (Activity) context;
            Context base = ((ContextWrapper) context).getBaseContext();
            if (base == context) break;
            context = base;
        }
        return null;
    }
}
