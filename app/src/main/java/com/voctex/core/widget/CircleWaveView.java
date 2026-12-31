package com.voctex.core.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 可交互的多风格水波扩散控件：支持经典同心波、极简线框波与径向光晕波，
 * 并支持中心/底部扩散原点、速度与密度调节、双色主题以及触摸落点涟漪。
 */
public class CircleWaveView extends View {
    /** 水波视觉风格。 */
    public enum WaveStyle {
        /** 经典同心扩散波（描边 + 半透明实心带）。 */
        RIPPLE,
        /** 极简通透细线波纹。 */
        RING_ONLY,
        /** 径向光晕声呐波。 */
        RADAR
    }

    private static final long FRAME_DELAY_MS = 16L;
    private static final int MAX_TOUCH_RIPPLES = 12;

    private float mWidth;
    private float mHeight;
    private float centerX;
    private float centerY;
    private float floatRadius;
    private float maxRadius = -1f;
    private float customMaxRadius = -1f;

    private volatile boolean started = false;
    private boolean autoStart = true;
    private boolean userPaused = false;

    private final Paint mLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mSolidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTouchPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    @ColorInt
    private int waveColor = 0xFF007674;
    @ColorInt
    private int secondaryColor = 0xFF5CE6E1;
    private int waveInterval;
    private boolean centerAlign = true;
    private float bottomMargin = 0f;
    private boolean fillCircle = true;
    private float speed = 1.0f;
    private WaveStyle waveStyle = WaveStyle.RIPPLE;
    private boolean touchRippleEnabled = true;

    private RadialGradient mRadialGradient;
    private final List<TouchRipple> touchRipples = new ArrayList<>();
    private final Runnable frame = this::advanceWave;

    private static final class TouchRipple {
        final float x;
        final float y;
        float radius;
        final float maxRadius;

        TouchRipple(float x, float y, float maxRadius) {
            this.x = x;
            this.y = y;
            this.radius = 0f;
            this.maxRadius = maxRadius;
        }
    }

    public CircleWaveView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CircleWaveView(Context context) {
        this(context, null, 0);
    }

    public CircleWaveView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        initView();
    }

    private void initView() {
        waveInterval = Math.max(16, Math.round(dpToPxFloat(28f)));

        mLinePaint.setStyle(Paint.Style.STROKE);
        mLinePaint.setStrokeWidth(dpToPxFloat(1.6f));

        mSolidPaint.setStyle(Paint.Style.STROKE);
        mGlowPaint.setStyle(Paint.Style.FILL);
        mCorePaint.setStyle(Paint.Style.FILL);
        mTouchPaint.setStyle(Paint.Style.STROKE);
        mTouchPaint.setStrokeWidth(dpToPxFloat(2.2f));

        syncPaints();
    }

    /** 根据当前控件尺寸重新计算圆心、最大半径和径向光晕着色器。 */
    private void updateGeometry(int width, int height) {
        mWidth = width;
        mHeight = height;
        if (mWidth <= 0f || mHeight <= 0f) {
            maxRadius = -1f;
            return;
        }
        centerX = mWidth / 2.0f;
        centerY = centerAlign ? mHeight / 2.0f : Math.max(0f, mHeight - bottomMargin);

        float autoMaxRadius;
        if (centerAlign) {
            autoMaxRadius = Math.min(mWidth, mHeight) / 2.0f - dpToPxFloat(4f);
        } else {
            autoMaxRadius = Math.min(mWidth * 0.65f, mHeight - bottomMargin - dpToPxFloat(4f));
        }
        maxRadius = customMaxRadius > 0f ? customMaxRadius : Math.max(dpToPxFloat(16f), autoMaxRadius);
        floatRadius = floatRadius % Math.max(1, waveInterval);
        rebuildGlowShader();
    }

    private void syncPaints() {
        mLinePaint.setColor(waveColor);
        mSolidPaint.setColor(waveColor);
        mSolidPaint.setStrokeWidth(Math.max(4f, waveInterval));
        mCorePaint.setColor(secondaryColor);
        mTouchPaint.setColor(secondaryColor);
        rebuildGlowShader();
    }

    private void rebuildGlowShader() {
        if (maxRadius <= 0f) {
            mRadialGradient = null;
            return;
        }
        int inner = withAlpha(secondaryColor, 92);
        int middle = withAlpha(waveColor, 46);
        int outer = withAlpha(waveColor, 0);
        mRadialGradient = new RadialGradient(
                centerX, centerY, Math.max(1f, maxRadius),
                new int[]{inner, middle, outer},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP);
        mGlowPaint.setShader(mRadialGradient);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateGeometry(w, h);
        if (autoStart && !userPaused && w > 0 && h > 0) {
            start();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getWidth() > 0 && getHeight() > 0) {
            updateGeometry(getWidth(), getHeight());
            if (autoStart && !userPaused) {
                start();
            }
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (hasWindowFocus) {
            if (getWidth() > 0 && getHeight() > 0) {
                updateGeometry(getWidth(), getHeight());
            }
            if (autoStart && !userPaused) {
                start();
            }
        } else {
            pauseInternal();
        }
    }

    @Override
    public void onDetachedFromWindow() {
        pauseInternal();
        super.onDetachedFromWindow();
    }

    /** 启动水波扩散动画。 */
    public void start() {
        userPaused = false;
        if (!started) {
            started = true;
            removeCallbacks(frame);
            post(frame);
        }
    }

    /** 暂停水波扩散动画，停止后续刷新。 */
    public void stop() {
        userPaused = true;
        pauseInternal();
    }

    private void pauseInternal() {
        started = false;
        removeCallbacks(frame);
    }

    /** 重置水波相位与触摸涟漪。 */
    public void reset() {
        floatRadius = 0f;
        touchRipples.clear();
        invalidate();
    }

    /** 当前是否处于主循环播放状态。 */
    public boolean isRunning() {
        return started;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (maxRadius <= 0.0f) {
            return;
        }

        if (waveStyle == WaveStyle.RADAR && mRadialGradient != null) {
            canvas.drawCircle(centerX, centerY, maxRadius, mGlowPaint);
        }

        int interval = Math.max(8, waveInterval);
        float radius = floatRadius % interval;
        boolean shouldFill = fillCircle && waveStyle != WaveStyle.RING_ONLY;
        mSolidPaint.setStrokeWidth(interval);

        while (radius < maxRadius) {
            float progress = Math.min(1f, Math.max(0f, radius / maxRadius));
            int alpha = (int) (240f * (1f - progress) * (1f - progress * 0.35f));
            if (alpha <= 0) {
                break;
            }
            if (shouldFill) {
                float fillRadius = radius - interval / 2f;
                if (fillRadius > 0f) {
                    int fillAlpha = waveStyle == WaveStyle.RADAR ? (alpha / 5) : (alpha / 4);
                    mSolidPaint.setAlpha(fillAlpha);
                    canvas.drawCircle(centerX, centerY, fillRadius, mSolidPaint);
                }
            }
            mLinePaint.setAlpha(alpha);
            mLinePaint.setStrokeWidth(dpToPxFloat(waveStyle == WaveStyle.RING_ONLY ? 2.0f : 1.5f));
            canvas.drawCircle(centerX, centerY, radius, mLinePaint);
            radius += interval;
        }

        // 中心发射源呼吸光点
        float pulse = 0.5f + 0.5f * (float) Math.sin((floatRadius / interval) * Math.PI * 2.0);
        float coreRadius = dpToPxFloat(waveStyle == WaveStyle.RADAR ? 5.5f : 4.0f) + pulse * dpToPxFloat(2.0f);
        mCorePaint.setAlpha(waveStyle == WaveStyle.RING_ONLY ? 190 : 230);
        canvas.drawCircle(centerX, centerY, coreRadius, mCorePaint);

        // 绘制点击/手动触发的独立脉冲波纹
        for (int i = 0; i < touchRipples.size(); i++) {
            TouchRipple ripple = touchRipples.get(i);
            float t = Math.min(1f, ripple.radius / Math.max(1f, ripple.maxRadius));
            int alpha = (int) (255f * (1f - t));
            if (alpha > 0) {
                mTouchPaint.setAlpha(alpha);
                mTouchPaint.setStrokeWidth(dpToPxFloat(2.8f * (1f - t * 0.5f)));
                canvas.drawCircle(ripple.x, ripple.y, ripple.radius, mTouchPaint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!touchRippleEnabled || !isEnabled()) {
            return super.onTouchEvent(event);
        }
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            triggerTouchRipple(event.getX(), event.getY());
            performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** 在指定坐标激起一道独立扩散并渐隐的水波涟漪。 */
    public void triggerTouchRipple(float x, float y) {
        float rippleMax = maxRadius > 0f ? maxRadius * 0.85f : dpToPxFloat(96f);
        if (touchRipples.size() >= MAX_TOUCH_RIPPLES) {
            touchRipples.remove(0);
        }
        touchRipples.add(new TouchRipple(x, y, rippleMax));
        invalidate();
        if (!started) {
            removeCallbacks(frame);
            postDelayed(frame, FRAME_DELAY_MS);
        }
    }

    /** 从当前圆心发射一道高亮脉冲波纹。 */
    public void triggerCenterPulse() {
        float x = mWidth > 0f ? centerX : getWidth() / 2f;
        float y = mHeight > 0f ? centerY : getHeight() / 2f;
        triggerTouchRipple(x, y);
    }

    /** 推进水波半径与触摸涟漪，仅在播放中或存在未结束的触摸涟漪时安排后续帧。 */
    private void advanceWave() {
        float step = dpToPxFloat(1.35f) * speed;
        if (started && maxRadius > 0f) {
            int interval = Math.max(8, waveInterval);
            floatRadius = (floatRadius + step) % interval;
        }
        if (!touchRipples.isEmpty()) {
            float touchStep = dpToPxFloat(2.8f) * Math.max(0.6f, speed);
            Iterator<TouchRipple> it = touchRipples.iterator();
            while (it.hasNext()) {
                TouchRipple ripple = it.next();
                ripple.radius += touchStep;
                if (ripple.radius >= ripple.maxRadius) {
                    it.remove();
                }
            }
        }
        invalidate();
        if (started || !touchRipples.isEmpty()) {
            postDelayed(frame, FRAME_DELAY_MS);
        }
    }

    public void setMaxRadius(float maxRadius) {
        this.customMaxRadius = maxRadius;
        this.maxRadius = maxRadius;
        rebuildGlowShader();
        invalidate();
    }

    public void setWaveColor(@ColorInt int waveColor) {
        this.waveColor = waveColor;
        syncPaints();
        invalidate();
    }

    @ColorInt
    public int getWaveColor() {
        return waveColor;
    }

    public void setSecondaryColor(@ColorInt int secondaryColor) {
        this.secondaryColor = secondaryColor;
        syncPaints();
        invalidate();
    }

    @ColorInt
    public int getSecondaryColor() {
        return secondaryColor;
    }

    public void setWaveInterval(int waveInterval) {
        this.waveInterval = Math.max(12, waveInterval);
        this.floatRadius = this.floatRadius % this.waveInterval;
        syncPaints();
        invalidate();
    }

    public int getWaveInterval() {
        return waveInterval;
    }

    public void setCenterAlign(boolean centerAlign) {
        this.centerAlign = centerAlign;
        if (getWidth() > 0 && getHeight() > 0) {
            updateGeometry(getWidth(), getHeight());
        }
        invalidate();
    }

    public boolean isCenterAlign() {
        return centerAlign;
    }

    public void setFillCircle(boolean fillCircle) {
        this.fillCircle = fillCircle;
        invalidate();
    }

    public boolean isFillCircle() {
        return fillCircle;
    }

    public void setSpeed(float speed) {
        this.speed = Math.max(0.2f, Math.min(3.0f, speed));
    }

    public float getSpeed() {
        return speed;
    }

    public void setWaveStyle(@NonNull WaveStyle style) {
        this.waveStyle = style;
        invalidate();
    }

    @NonNull
    public WaveStyle getWaveStyle() {
        return waveStyle;
    }

    public void setTouchRippleEnabled(boolean enabled) {
        this.touchRippleEnabled = enabled;
    }

    public boolean isTouchRippleEnabled() {
        return touchRippleEnabled;
    }

    public void setAutoStart(boolean autoStart) {
        this.autoStart = autoStart;
    }

    public int getActiveTouchRippleCount() {
        return touchRipples.size();
    }

    private float dpToPxFloat(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }

    @ColorInt
    private static int withAlpha(@ColorInt int color, int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        return (color & 0x00FFFFFF) | (clamped << 24);
    }
}
