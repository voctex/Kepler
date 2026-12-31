package com.voctex.core.widget;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.os.Build;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 多模式圆弧与扩散圆环控件：支持多层脉冲圆环、双轨反向旋转圆弧、呼吸伸缩圆弧与雷达圆弧扫描，
 * 并支持颜色渐变、层数、弧度跨度、线宽、速度调节与触摸/按钮发射脉冲环。
 */
public class ExpandingRingView extends View {
    /** 圆弧/圆环动效模式。 */
    public enum ArcMode {
        /** 多层错相扩散圆环。 */
        EXPANDING_RINGS,
        /** 多轨反向旋转渐变圆弧。 */
        ROTATING_ARCS,
        /** 呼吸伸缩律动圆弧。 */
        BREATHING_ARC,
        /** 雷达扇形圆弧扫描。 */
        RADAR_SWEEP
    }

    private static final int DEFAULT_INTERVAL_MS = 16;
    private static final int MAX_PULSES = 8;

    private final Runnable frame = this::advanceArc;
    private int intervalTime = DEFAULT_INTERVAL_MS;
    private boolean running = false;

    private int mWidth;
    private int mHeight;
    private float radius;
    private float arcDist;
    private float centerX;
    private float centerY;

    private float phase = 0f; // 0..1 归一化循环相位
    private float rotationAngle = 0f; // 累计旋转角度（度）

    @ColorInt
    private int ringColor = 0xFF168E9E;
    @ColorInt
    private int secondaryColor = 0xFF5CE6E1;
    private ArcMode arcMode = ArcMode.ROTATING_ARCS;
    private int ringCount = 3;
    private float sweepAngle = 210f;
    private float strokeWidthDp = 4.0f;
    private float speed = 1.0f;
    private boolean touchPulseEnabled = true;

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();
    private final Matrix shaderMatrix = new Matrix();

    private SweepGradient arcSweepGradient;
    private SweepGradient radarSweepGradient;
    private final List<PulseRing> pulses = new ArrayList<>();

    private static final class PulseRing {
        float progress; // 0..1
    }

    /** 使用当前上下文创建扩散圆环。 */
    public ExpandingRingView(Context context) {
        super(context);
        initView();
    }

    /** 根据布局属性创建扩散圆环。 */
    public ExpandingRingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initView();
    }

    /** 使用布局属性和主题的默认样式初始化扩散圆环。 */
    public ExpandingRingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initView();
    }

    /** 将布局属性、默认样式属性和备用样式资源传给扩散圆环。 */
    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    public ExpandingRingView(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        initView();
    }

    private void initView() {
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeJoin(Paint.Join.ROUND);
        ringPaint.setStrokeCap(Paint.Cap.ROUND);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);
        corePaint.setStyle(Paint.Style.FILL);

        pulsePaint.setStyle(Paint.Style.STROKE);
        pulsePaint.setStrokeCap(Paint.Cap.ROUND);
        syncPaints();
    }

    private void syncPaints() {
        ringPaint.setColor(ringColor);
        ringPaint.setStrokeWidth(dpToPxFloat(strokeWidthDp));
        trackPaint.setColor(withAlpha(ringColor, 38));
        trackPaint.setStrokeWidth(Math.max(dpToPxFloat(1.2f), dpToPxFloat(strokeWidthDp) * 0.45f));
        corePaint.setColor(secondaryColor);
        pulsePaint.setColor(secondaryColor);
        rebuildShaders();
    }

    private void rebuildShaders() {
        if (radius <= 0f) {
            arcSweepGradient = null;
            radarSweepGradient = null;
            return;
        }
        arcSweepGradient = new SweepGradient(
                centerX, centerY,
                new int[]{
                        withAlpha(ringColor, 20),
                        withAlpha(ringColor, 210),
                        withAlpha(secondaryColor, 255),
                        withAlpha(ringColor, 20)
                },
                new float[]{0f, 0.45f, 0.88f, 1f});

        float sweepFraction = Math.max(0.08f, Math.min(0.92f, sweepAngle / 360f));
        radarSweepGradient = new SweepGradient(
                centerX, centerY,
                new int[]{
                        withAlpha(secondaryColor, 0),
                        withAlpha(ringColor, 48),
                        withAlpha(secondaryColor, 155),
                        withAlpha(secondaryColor, 0)
                },
                new float[]{0f, sweepFraction * 0.55f, sweepFraction, Math.min(1f, sweepFraction + 0.02f)});
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateGeometry(w, h);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        int measuredWidth = getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec);
        int measuredHeight = getDefaultSize(getSuggestedMinimumHeight(), heightMeasureSpec);
        updateGeometry(measuredWidth, measuredHeight);
    }

    private void updateGeometry(int width, int height) {
        mWidth = width;
        mHeight = height;
        centerX = mWidth / 2f;
        centerY = mHeight / 2f;
        float strokePad = dpToPxFloat(strokeWidthDp) / 2f + dpToPxFloat(4f);
        radius = Math.max(0f, Math.min(mWidth, mHeight) / 2f - strokePad);
        arcDist = radius * 0.35f;
        rebuildShaders();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (radius <= 0f) {
            return;
        }

        switch (arcMode) {
            case EXPANDING_RINGS:
                drawExpandingRings(canvas);
                break;
            case ROTATING_ARCS:
                drawRotatingArcs(canvas);
                break;
            case BREATHING_ARC:
                drawBreathingArc(canvas);
                break;
            case RADAR_SWEEP:
                drawRadarSweep(canvas);
                break;
        }

        drawPulses(canvas);
    }

    private void drawExpandingRings(Canvas canvas) {
        ringPaint.setShader(null);
        float strokePx = dpToPxFloat(strokeWidthDp);
        ringPaint.setStrokeWidth(strokePx);

        int count = Math.max(1, ringCount);
        float startRadius = Math.max(dpToPxFloat(8f), arcDist * 0.45f);
        float span = Math.max(1f, radius - startRadius);

        for (int i = 0; i < count; i++) {
            float t = (phase + (float) i / count) % 1.0f;
            float currentRadius = startRadius + span * t;
            int alpha = (int) (245f * (1f - t) * (1f - t * 0.25f));
            ringPaint.setColor(blendColors(ringColor, secondaryColor, t));
            ringPaint.setAlpha(alpha);
            canvas.drawCircle(centerX, centerY, currentRadius, ringPaint);
        }

        // 中心呼吸核
        float breathe = 0.5f + 0.5f * (float) Math.sin(phase * Math.PI * 2.0);
        corePaint.setColor(ringColor);
        corePaint.setAlpha(215);
        canvas.drawCircle(centerX, centerY, dpToPxFloat(5f) + breathe * dpToPxFloat(2.5f), corePaint);
    }

    private void drawRotatingArcs(Canvas canvas) {
        int count = Math.max(1, ringCount);
        float strokePx = dpToPxFloat(strokeWidthDp);
        float gap = strokePx + dpToPxFloat(6f);
        float minOrbit = Math.max(dpToPxFloat(14f), radius * 0.28f);

        for (int i = 0; i < count; i++) {
            float orbitRadius = radius - i * gap;
            if (orbitRadius < minOrbit) {
                break;
            }
            arcBounds.set(centerX - orbitRadius, centerY - orbitRadius,
                    centerX + orbitRadius, centerY + orbitRadius);

            // 轨道底圈
            trackPaint.setColor(withAlpha(i % 2 == 0 ? ringColor : secondaryColor, 34));
            trackPaint.setStrokeWidth(Math.max(dpToPxFloat(1.2f), strokePx * 0.42f));
            canvas.drawCircle(centerX, centerY, orbitRadius, trackPaint);

            // 交错反向旋转圆弧
            float direction = (i % 2 == 0) ? 1f : -1f;
            float layerSpeed = 1f + i * 0.35f;
            float startAngle = (rotationAngle * direction * layerSpeed + i * 72f) % 360f;
            float layerSweep = Math.max(24f, sweepAngle - i * 18f);

            ringPaint.setStrokeWidth(Math.max(dpToPxFloat(1.8f), strokePx * (1f - i * 0.08f)));
            if (arcSweepGradient != null) {
                shaderMatrix.reset();
                shaderMatrix.setRotate(startAngle - 12f, centerX, centerY);
                arcSweepGradient.setLocalMatrix(shaderMatrix);
                ringPaint.setShader(arcSweepGradient);
                ringPaint.setAlpha(255 - i * 24);
            } else {
                ringPaint.setShader(null);
                ringPaint.setColor(i % 2 == 0 ? ringColor : secondaryColor);
                ringPaint.setAlpha(240 - i * 25);
            }
            canvas.drawArc(arcBounds, startAngle, layerSweep, false, ringPaint);
        }
        ringPaint.setShader(null);

        corePaint.setColor(secondaryColor);
        corePaint.setAlpha(210);
        canvas.drawCircle(centerX, centerY, dpToPxFloat(4f), corePaint);
    }

    private void drawBreathingArc(Canvas canvas) {
        ringPaint.setShader(null);
        float strokePx = dpToPxFloat(strokeWidthDp);
        float breathe = 0.5f + 0.5f * (float) Math.sin(phase * Math.PI * 2.0);
        float minSweep = Math.max(24f, sweepAngle * 0.22f);
        float dynamicSweep = minSweep + (sweepAngle - minSweep) * breathe;

        int count = Math.max(1, ringCount);
        float step = (radius * 0.55f) / count;
        for (int i = 0; i < count; i++) {
            float orbit = radius - i * step;
            if (orbit < dpToPxFloat(12f)) {
                break;
            }
            arcBounds.set(centerX - orbit, centerY - orbit, centerX + orbit, centerY + orbit);
            trackPaint.setColor(withAlpha(ringColor, 30));
            trackPaint.setStrokeWidth(dpToPxFloat(1.4f));
            canvas.drawCircle(centerX, centerY, orbit, trackPaint);

            float offset = (i % 2 == 0 ? rotationAngle : -rotationAngle * 0.85f) + i * 110f;
            float arcSpan = Math.max(20f, dynamicSweep * (1f - i * 0.12f));
            ringPaint.setStrokeWidth(Math.max(dpToPxFloat(2f), strokePx * (1f - i * 0.1f)));
            ringPaint.setColor(blendColors(ringColor, secondaryColor, (float) i / count));
            ringPaint.setAlpha(245 - i * 28);
            canvas.drawArc(arcBounds, offset, arcSpan, false, ringPaint);
        }

        corePaint.setColor(blendColors(ringColor, secondaryColor, breathe));
        corePaint.setAlpha((int) (140 + 100 * breathe));
        canvas.drawCircle(centerX, centerY, dpToPxFloat(4.5f) + breathe * dpToPxFloat(4f), corePaint);
    }

    private void drawRadarSweep(Canvas canvas) {
        int rings = Math.max(2, ringCount + 1);
        trackPaint.setColor(withAlpha(ringColor, 54));
        trackPaint.setStrokeWidth(dpToPxFloat(1.1f));

        // 同心刻度圆与十字参考线
        for (int i = 1; i <= rings; i++) {
            canvas.drawCircle(centerX, centerY, radius * i / rings, trackPaint);
        }
        canvas.drawLine(centerX - radius, centerY, centerX + radius, centerY, trackPaint);
        canvas.drawLine(centerX, centerY - radius, centerX, centerY + radius, trackPaint);

        // 旋转渐变扫描扇区
        arcBounds.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
        if (radarSweepGradient != null) {
            shaderMatrix.reset();
            shaderMatrix.setRotate(rotationAngle, centerX, centerY);
            radarSweepGradient.setLocalMatrix(shaderMatrix);
            fillPaint.setShader(radarSweepGradient);
            canvas.drawArc(arcBounds, rotationAngle, sweepAngle, true, fillPaint);
            fillPaint.setShader(null);
        }

        // 外缘亮弧头与扫描指针线
        ringPaint.setShader(null);
        ringPaint.setColor(secondaryColor);
        ringPaint.setAlpha(235);
        ringPaint.setStrokeWidth(dpToPxFloat(strokeWidthDp));
        float headSweep = Math.min(sweepAngle, 52f);
        canvas.drawArc(arcBounds, rotationAngle + sweepAngle - headSweep, headSweep, false, ringPaint);

        double tipRad = Math.toRadians(rotationAngle + sweepAngle);
        float tipX = centerX + (float) (radius * Math.cos(tipRad));
        float tipY = centerY + (float) (radius * Math.sin(tipRad));
        ringPaint.setStrokeWidth(dpToPxFloat(1.8f));
        canvas.drawLine(centerX, centerY, tipX, tipY, ringPaint);

        corePaint.setColor(secondaryColor);
        corePaint.setAlpha(240);
        canvas.drawCircle(centerX, centerY, dpToPxFloat(4f), corePaint);
    }

    private void drawPulses(Canvas canvas) {
        if (pulses.isEmpty()) {
            return;
        }
        for (int i = 0; i < pulses.size(); i++) {
            PulseRing pulse = pulses.get(i);
            float t = pulse.progress;
            float r = dpToPxFloat(6f) + (radius - dpToPxFloat(6f)) * t;
            int alpha = (int) (255f * (1f - t));
            if (alpha > 0) {
                pulsePaint.setColor(secondaryColor);
                pulsePaint.setAlpha(alpha);
                pulsePaint.setStrokeWidth(dpToPxFloat(Math.max(1.5f, strokeWidthDp * (1f - t * 0.45f))));
                canvas.drawCircle(centerX, centerY, r, pulsePaint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!touchPulseEnabled || !isEnabled()) {
            return super.onTouchEvent(event);
        }
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            emitPulse();
            performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** 发射一道高亮光环脉冲，暂停时也会独立完成本次脉冲。 */
    public void emitPulse() {
        if (pulses.size() >= MAX_PULSES) {
            pulses.remove(0);
        }
        pulses.add(new PulseRing());
        invalidate();
        if (!running) {
            removeCallbacks(frame);
            postDelayed(frame, intervalTime);
        }
    }

    /** 按毫秒设置首帧延迟和刷新间隔，重复启动前撤销旧回调。 */
    public void setDuration(int waitTime, int intervalTime) {
        cancel();
        this.intervalTime = Math.max(8, intervalTime);
        this.running = true;
        postDelayed(frame, Math.max(0, waitTime));
    }

    /** 按默认 60fps 帧率启动动画。 */
    public void start() {
        if (!running) {
            running = true;
            removeCallbacks(frame);
            post(frame);
        }
    }

    /** 暂停主动画循环。 */
    public void pause() {
        cancel();
    }

    /** 重置相位、角度与脉冲队列。 */
    public void reset() {
        phase = 0f;
        rotationAngle = 0f;
        pulses.clear();
        invalidate();
    }

    /** 当前是否处于运行状态。 */
    public boolean isRunning() {
        return running;
    }

    /** 推进圆环/圆弧位置与脉冲，并安排下一帧。 */
    private void advanceArc() {
        float timeScale = intervalTime / 16f;
        if (running) {
            phase = (phase + 0.011f * speed * timeScale) % 1.0f;
            rotationAngle = (rotationAngle + 2.4f * speed * timeScale) % 360f;
        }
        if (!pulses.isEmpty()) {
            float pulseStep = 0.032f * Math.max(0.6f, speed) * timeScale;
            Iterator<PulseRing> it = pulses.iterator();
            while (it.hasNext()) {
                PulseRing pulse = it.next();
                pulse.progress += pulseStep;
                if (pulse.progress >= 1.0f) {
                    it.remove();
                }
            }
        }
        invalidate();
        if (running || !pulses.isEmpty()) {
            postDelayed(frame, intervalTime);
        }
    }

    /** 停止刷新，允许下次打开窗口时重新播放。 */
    public void cancel() {
        running = false;
        removeCallbacks(frame);
    }

    /** 在控件脱离窗口时清理未执行的回调。 */
    @Override
    protected void onDetachedFromWindow() {
        cancel();
        super.onDetachedFromWindow();
    }

    public void setArcMode(@NonNull ArcMode mode) {
        this.arcMode = mode;
        rebuildShaders();
        invalidate();
    }

    @NonNull
    public ArcMode getArcMode() {
        return arcMode;
    }

    public void setRingColor(@ColorInt int color) {
        this.ringColor = color;
        syncPaints();
        invalidate();
    }

    @ColorInt
    public int getRingColor() {
        return ringColor;
    }

    public void setSecondaryColor(@ColorInt int color) {
        this.secondaryColor = color;
        syncPaints();
        invalidate();
    }

    @ColorInt
    public int getSecondaryColor() {
        return secondaryColor;
    }

    public void setRingCount(int count) {
        this.ringCount = Math.max(1, Math.min(5, count));
        invalidate();
    }

    public int getRingCount() {
        return ringCount;
    }

    public void setSweepAngle(float degrees) {
        this.sweepAngle = Math.max(30f, Math.min(330f, degrees));
        rebuildShaders();
        invalidate();
    }

    public float getSweepAngle() {
        return sweepAngle;
    }

    public void setStrokeWidthDp(float dp) {
        this.strokeWidthDp = Math.max(1.5f, Math.min(10f, dp));
        if (mWidth > 0 && mHeight > 0) {
            updateGeometry(mWidth, mHeight);
        }
        syncPaints();
        invalidate();
    }

    public float getStrokeWidthDp() {
        return strokeWidthDp;
    }

    public void setSpeed(float speed) {
        this.speed = Math.max(0.2f, Math.min(3.0f, speed));
    }

    public float getSpeed() {
        return speed;
    }

    public void setTouchPulseEnabled(boolean enabled) {
        this.touchPulseEnabled = enabled;
    }

    public boolean isTouchPulseEnabled() {
        return touchPulseEnabled;
    }

    public int getActivePulseCount() {
        return pulses.size();
    }

    public int dip2px(float dipValue) {
        return (int) (dpToPxFloat(dipValue) + 0.5f);
    }

    private float dpToPxFloat(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }

    @ColorInt
    private static int withAlpha(@ColorInt int color, int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        return (color & 0x00FFFFFF) | (clamped << 24);
    }

    @ColorInt
    private static int blendColors(@ColorInt int startColor, @ColorInt int endColor, float ratio) {
        float t = Math.max(0f, Math.min(1f, ratio));
        int a = (int) (((startColor >>> 24) & 0xFF) + (((endColor >>> 24) & 0xFF) - ((startColor >>> 24) & 0xFF)) * t);
        int r = (int) (((startColor >>> 16) & 0xFF) + (((endColor >>> 16) & 0xFF) - ((startColor >>> 16) & 0xFF)) * t);
        int g = (int) (((startColor >>> 8) & 0xFF) + (((endColor >>> 8) & 0xFF) - ((startColor >>> 8) & 0xFF)) * t);
        int b = (int) ((startColor & 0xFF) + ((endColor & 0xFF) - (startColor & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
