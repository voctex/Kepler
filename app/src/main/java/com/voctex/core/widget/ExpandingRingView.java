package com.voctex.core.widget;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;


/**
 * Created by Voctex on 2016/8/23.
 * 不爽就来大战300回合
 */
public class ExpandingRingView extends View {
    private final Runnable frame = this::advanceArc;
    private int intervalTime;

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

    private int mWidth,mHeight,radius;
    private Paint picPaint=new Paint();
    private int arcDist;
    private int index;

    private RadialGradient mRadialGradient;

    private void initView(){
        picPaint.setColor(Color.RED);
        picPaint.setAntiAlias(true);
        picPaint.setStrokeJoin(Paint.Join.ROUND);
        picPaint.setStrokeCap(Paint.Cap.ROUND);
        picPaint.setStyle(Paint.Style.STROKE);
//        picPaint.setStrokeWidth(0.1f);


        //1.圆心X坐标2.Y坐标3.半径 4.颜色数组 5.相对位置数组，可为null 6.渲染器平铺模式
        mRadialGradient = new RadialGradient(240, 240, 240, new int[] {
                Color.YELLOW, Color.GREEN, Color.TRANSPARENT, Color.RED }, null,
                Shader.TileMode.REPEAT);
//        picPaint.setst
    }

    /** 使用同一支画笔绘制扩散圆环，每帧只绘制一次。 */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (radius <= 0) return;
        picPaint.setColor(0xFF168E9E);
        picPaint.setStrokeWidth(dip2px(3));
        picPaint.setAlpha(255 - 200 * index / Math.max(1, arcDist));
        canvas.drawCircle(mWidth / 2f, mHeight / 2f, arcDist + index, picPaint);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        mWidth = getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec);
        mHeight = getDefaultSize(getSuggestedMinimumHeight(), heightMeasureSpec);
        Log.i("tag_voctex", "height=" + mHeight + "--width=" + mWidth);
        if (mWidth > mHeight) {
            radius = mHeight / 2;
        } else {
            radius = mWidth / 2;
        }
        arcDist=radius/2;
    }

    /** 按毫秒设置首帧延迟和刷新间隔，重复启动前撤销旧回调。 */
    public void setDuration(int waiTime, int intervalTime) {
        cancel();
        this.intervalTime = Math.max(1, intervalTime);
        postDelayed(frame, waiTime);
    }

    /** 推进圆环位置并安排下一帧。 */
    private void advanceArc() {
        index = (index + 2) % Math.max(1, arcDist);
        invalidate();
        postDelayed(frame, intervalTime);
    }

    /** 停止刷新，允许下次打开窗口时重新播放。 */
    public void cancel() {
        removeCallbacks(frame);
    }

    /** 在控件脱离窗口时清理未执行的回调。 */
    @Override
    protected void onDetachedFromWindow() {
        cancel();
        super.onDetachedFromWindow();
    }

    /**
     * 装换成圆形的bitmap
     */
    private Bitmap createRoundConerImage(Bitmap source) {
        final Paint paint = new Paint();
        paint.setAntiAlias(true);
        Bitmap target = Bitmap.createBitmap(mWidth, mHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(target);
        RectF rect = new RectF(0, 0, source.getWidth(), source.getHeight());
        canvas.drawRoundRect(rect, radius, radius, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(source, 0, 0, paint);
        return target;
    }

    public int dip2px(float dipValue) {
        final float scale = getContext().getResources().getDisplayMetrics().density;
        return (int) (dipValue * scale + 0.5f);
    }
}
