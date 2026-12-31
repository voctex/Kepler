package com.voctex.feature.examples.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

import com.voctex.R;
import com.voctex.core.widget.CircleWaveView;
import com.voctex.core.widget.CircleWaveView.WaveStyle;
import com.voctex.core.widget.ExpandingRingView;
import com.voctex.core.widget.ExpandingRingView.ArcMode;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37}, qualifiers = "zh-rCN-night")
public class WaveArcDemoTest {

    /** 验证三标签切换、播放暂停控制、发射脉冲及画布触摸交互。 */
    @Test
    public void switchesTabsControlsPlaybackAndSpawnsPulses() {
        try (var controller = Robolectric.buildActivity(WaveArcDemoActivity.class).setup()) {
            WaveArcDemoActivity activity = controller.get();
            CircleWaveView waveView = activity.findViewById(R.id.wave_view);
            ExpandingRingView arcView = activity.findViewById(R.id.arc_view);

            // 默认进入联动预览并处于播放状态
            assertEquals(View.VISIBLE, activity.findViewById(R.id.wave_pane_wave).getVisibility());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.wave_pane_arc).getVisibility());
            assertTrue(waveView.isRunning());
            assertTrue(arcView.isRunning());
            assertEquals("播放中 · 1.0x", activity.<TextView>findViewById(R.id.wave_stage_badge).getText().toString());

            // 切换到水波工坊
            activity.findViewById(R.id.wave_tab_wave).performClick();
            assertEquals(View.VISIBLE, activity.findViewById(R.id.wave_pane_wave).getVisibility());
            assertEquals(View.GONE, activity.findViewById(R.id.wave_pane_arc).getVisibility());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.wave_controls_group).getVisibility());
            assertEquals(View.GONE, activity.findViewById(R.id.arc_controls_group).getVisibility());
            assertTrue(waveView.isRunning());
            assertFalse(arcView.isRunning());

            // 切换到圆弧工坊
            activity.findViewById(R.id.wave_tab_arc).performClick();
            assertEquals(View.GONE, activity.findViewById(R.id.wave_pane_wave).getVisibility());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.wave_pane_arc).getVisibility());
            assertFalse(waveView.isRunning());
            assertTrue(arcView.isRunning());

            // 切回联动预览并暂停播放
            activity.findViewById(R.id.wave_tab_both).performClick();
            activity.findViewById(R.id.wave_toggle_play).performClick();
            assertFalse(waveView.isRunning());
            assertFalse(arcView.isRunning());
            assertEquals("已暂停 · 1.0x", activity.<TextView>findViewById(R.id.wave_stage_badge).getText().toString());

            // 暂停时发射脉冲及触摸画布仍能生成独立涟漪/光环
            activity.findViewById(R.id.wave_emit_pulse).performClick();
            assertTrue(waveView.getActiveTouchRippleCount() >= 1);
            assertTrue(arcView.getActivePulseCount() >= 1);

            MotionEvent down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 40f, 40f, 0);
            assertTrue(waveView.onTouchEvent(down));
            assertTrue(arcView.onTouchEvent(down));
            down.recycle();
            assertTrue(waveView.getActiveTouchRippleCount() >= 2);
            assertTrue(arcView.getActivePulseCount() >= 2);
        }
    }

    /** 验证配色、水波与圆弧全部参数调节、跨重建恢复及一键重置。 */
    @Test
    public void tunesParametersPersistsAcrossRecreateAndResets() {
        try (var controller = Robolectric.buildActivity(WaveArcDemoActivity.class).setup()) {
            WaveArcDemoActivity activity = controller.get();
            CircleWaveView waveView = activity.findViewById(R.id.wave_view);
            ExpandingRingView arcView = activity.findViewById(R.id.arc_view);

            // 切换配色
            activity.findViewById(R.id.wave_color_violet).performClick();
            assertEquals("极光暮紫", activity.<TextView>findViewById(R.id.wave_palette_name).getText().toString());
            assertEquals(0xFF7C3AED, waveView.getWaveColor());
            assertEquals(0xFF7C3AED, arcView.getRingColor());

            // 调整速度与水波参数
            activity.<SeekBar>findViewById(R.id.wave_speed_seek).setProgress(17); // 2.0x
            assertEquals(2.0f, waveView.getSpeed(), 0.01f);
            assertEquals(2.0f, arcView.getSpeed(), 0.01f);

            activity.findViewById(R.id.wave_style_ring).performClick();
            assertEquals(WaveStyle.RING_ONLY, waveView.getWaveStyle());
            assertFalse(activity.findViewById(R.id.wave_fill_switch).isEnabled());

            activity.findViewById(R.id.wave_style_radar).performClick();
            assertEquals(WaveStyle.RADAR, waveView.getWaveStyle());
            assertTrue(activity.findViewById(R.id.wave_fill_switch).isEnabled());

            activity.<SwitchCompat>findViewById(R.id.wave_origin_switch).setChecked(true);
            assertFalse(waveView.isCenterAlign());

            // 调整圆弧模式与参数
            activity.findViewById(R.id.arc_mode_rings).performClick();
            assertEquals(ArcMode.EXPANDING_RINGS, arcView.getArcMode());
            assertFalse(activity.findViewById(R.id.arc_sweep_seek).isEnabled());
            assertEquals("360° 完整圆环", activity.<TextView>findViewById(R.id.arc_sweep_value).getText().toString());

            activity.findViewById(R.id.arc_mode_radar).performClick();
            assertEquals(ArcMode.RADAR_SWEEP, arcView.getArcMode());
            assertTrue(activity.findViewById(R.id.arc_sweep_seek).isEnabled());

            activity.<SeekBar>findViewById(R.id.arc_count_seek).setProgress(4); // 5 层
            activity.<SeekBar>findViewById(R.id.arc_sweep_seek).setProgress(12); // 150°
            activity.<SeekBar>findViewById(R.id.arc_stroke_seek).setProgress(10); // 7.0dp
            assertEquals(5, arcView.getRingCount());
            assertEquals(150f, arcView.getSweepAngle(), 0.01f);
            assertEquals(7.0f, arcView.getStrokeWidthDp(), 0.01f);

            // 重建 Activity 后应完整保留参数
            controller.recreate();
            activity = controller.get();
            shadowOf(Looper.getMainLooper()).idle();
            waveView = activity.findViewById(R.id.wave_view);
            arcView = activity.findViewById(R.id.arc_view);

            assertEquals("极光暮紫", activity.<TextView>findViewById(R.id.wave_palette_name).getText().toString());
            assertEquals(WaveStyle.RADAR, waveView.getWaveStyle());
            assertFalse(waveView.isCenterAlign());
            assertEquals(ArcMode.RADAR_SWEEP, arcView.getArcMode());
            assertEquals(5, arcView.getRingCount());
            assertEquals(150f, arcView.getSweepAngle(), 0.01f);
            assertEquals(7.0f, arcView.getStrokeWidthDp(), 0.01f);

            // 点击重置恢复默认值
            activity.findViewById(R.id.wave_reset).performClick();
            assertEquals("开普勒青", activity.<TextView>findViewById(R.id.wave_palette_name).getText().toString());
            assertEquals(WaveStyle.RIPPLE, waveView.getWaveStyle());
            assertTrue(waveView.isCenterAlign());
            assertEquals(ArcMode.ROTATING_ARCS, arcView.getArcMode());
            assertEquals(3, arcView.getRingCount());
            assertEquals(210f, arcView.getSweepAngle(), 0.01f);
            assertEquals(4.0f, arcView.getStrokeWidthDp(), 0.01f);
            assertTrue(waveView.isRunning());
            assertTrue(arcView.isRunning());
        }
    }

    /** 验证所有水波风格与圆弧模式在真实 Canvas 上绘制以及旧接口 setDuration 均正常无异常。 */
    @Test
    public void rendersAllWaveStylesAndArcModesWithoutCrash() {
        try (var controller = Robolectric.buildActivity(WaveArcDemoActivity.class).setup()) {
            WaveArcDemoActivity activity = controller.get();
            CircleWaveView waveView = activity.findViewById(R.id.wave_view);
            ExpandingRingView arcView = activity.findViewById(R.id.arc_view);

            int size = 240;
            waveView.measure(
                    View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY));
            waveView.layout(0, 0, size, size);

            arcView.measure(
                    View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY));
            arcView.layout(0, 0, size, size);

            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);

            waveView.triggerCenterPulse();
            for (WaveStyle style : WaveStyle.values()) {
                waveView.setWaveStyle(style);
                waveView.draw(canvas);
            }
            waveView.setCenterAlign(false);
            waveView.draw(canvas);

            arcView.setDuration(0, 25);
            assertTrue(arcView.isRunning());
            arcView.emitPulse();
            for (ArcMode mode : ArcMode.values()) {
                arcView.setArcMode(mode);
                arcView.draw(canvas);
            }
            arcView.cancel();
            assertFalse(arcView.isRunning());
            bitmap.recycle();
        }
    }
}
