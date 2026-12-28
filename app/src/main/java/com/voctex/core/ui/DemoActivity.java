package com.voctex.core.ui;

import android.content.Context;
import android.view.MotionEvent;

import androidx.appcompat.app.AppCompatActivity;

/** 旧示例的 AppCompat 宿主，左边缘右滑与系统返回共用 Jetpack 分发器。 */
public abstract class DemoActivity extends AppCompatActivity {
    protected final Context mContext = this;
    private float startX, startY;
    private boolean tracking;

    /** 仅识别从屏幕左边缘开始的水平手势，命中时取消子控件的点击。 */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        float density = getResources().getDisplayMetrics().density;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startX = event.getX();
                startY = event.getY();
                tracking = startX <= 20 * density;
                break;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(event.getY() - startY) > 48 * density) tracking = false;
                break;
            case MotionEvent.ACTION_UP:
                if (tracking && event.getX() - startX > 96 * density
                        && Math.abs(event.getY() - startY) < 48 * density) {
                    MotionEvent cancel = MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                    getOnBackPressedDispatcher().onBackPressed();
                    return true;
                }
                break;
            default:
                tracking = false;
        }
        return super.dispatchTouchEvent(event);
    }
}
