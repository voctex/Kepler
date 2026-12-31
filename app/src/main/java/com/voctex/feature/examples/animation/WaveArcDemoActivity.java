package com.voctex.feature.examples.animation;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.voctex.R;
import com.voctex.core.widget.CircleWaveView;
import com.voctex.core.widget.CircleWaveView.WaveStyle;
import com.voctex.core.widget.ExpandingRingView;
import com.voctex.core.widget.ExpandingRingView.ArcMode;
import com.voctex.databinding.ActivityWaveArcDemoBinding;

/** 水波与圆弧交互式动效工坊：支持双画布联动/单工坊专注、多模式切换、配色方案与实时参数调谐。 */
public final class WaveArcDemoActivity extends AppCompatActivity {
    private static final String STATE_TAB = "tab";
    private static final String STATE_PALETTE = "palette";
    private static final String STATE_PLAYING = "playing";
    private static final String STATE_SPEED_PROGRESS = "speed_progress";
    private static final String STATE_WAVE_STYLE = "wave_style";
    private static final String STATE_WAVE_INTERVAL_DP = "wave_interval_dp";
    private static final String STATE_WAVE_FILL = "wave_fill";
    private static final String STATE_WAVE_BOTTOM = "wave_bottom";
    private static final String STATE_ARC_MODE = "arc_mode";
    private static final String STATE_ARC_COUNT = "arc_count";
    private static final String STATE_ARC_SWEEP = "arc_sweep";
    private static final String STATE_ARC_STROKE_PROGRESS = "arc_stroke_progress";

    private static final int DEFAULT_SPEED_PROGRESS = 7; // 1.0x (0.3 + 7 * 0.1)
    private static final int MIN_INTERVAL_DP = 12;
    private static final int DEFAULT_INTERVAL_DP = 28;
    private static final int DEFAULT_ARC_COUNT = 3;
    private static final int MIN_SWEEP_DEG = 30;
    private static final int DEFAULT_SWEEP_DEG = 210;
    private static final int DEFAULT_STROKE_PROGRESS = 4; // 4.0dp (2.0 + 4 * 0.5)

    private enum StageTab {
        BOTH, WAVE, ARC
    }

    private enum Palette {
        TEAL(0xFF007674, 0xFF5CE6E1, R.string.wave_palette_teal),
        OCEAN(0xFF2563EB, 0xFF60A5FA, R.string.wave_palette_ocean),
        AMBER(0xFFD97706, 0xFFFBBF24, R.string.wave_palette_amber),
        VIOLET(0xFF7C3AED, 0xFFC084FC, R.string.wave_palette_violet),
        CORAL(0xFFE11D48, 0xFFFB7185, R.string.wave_palette_coral);

        @ColorInt final int primary;
        @ColorInt final int secondary;
        @StringRes final int label;

        Palette(@ColorInt int primary, @ColorInt int secondary, @StringRes int label) {
            this.primary = primary;
            this.secondary = secondary;
            this.label = label;
        }
    }

    private ActivityWaveArcDemoBinding binding;
    private boolean syncingControls;

    private StageTab tab = StageTab.BOTH;
    private Palette palette = Palette.TEAL;
    private boolean playing = true;
    private int speedProgress = DEFAULT_SPEED_PROGRESS;
    private WaveStyle waveStyle = WaveStyle.RIPPLE;
    private int waveIntervalDp = DEFAULT_INTERVAL_DP;
    private boolean waveFill = true;
    private boolean waveBottomOrigin = false;
    private ArcMode arcMode = ArcMode.ROTATING_ARCS;
    private int arcCount = DEFAULT_ARC_COUNT;
    private int arcSweepDeg = DEFAULT_SWEEP_DEG;
    private int arcStrokeProgress = DEFAULT_STROKE_PROGRESS;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        binding = ActivityWaveArcDemoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.waveToolbar.setNavigationOnClickListener(v -> finish());
        binding.waveView.setAutoStart(false);

        if (state != null) {
            restoreState(state);
        }

        bindListeners();
        applyAllToViews();
        renderUi();
    }

    @Override
    protected void onStart() {
        super.onStart();
        syncPlayback();
    }

    @Override
    protected void onStop() {
        binding.waveView.stop();
        binding.arcView.cancel();
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        state.putInt(STATE_TAB, tab.ordinal());
        state.putInt(STATE_PALETTE, palette.ordinal());
        state.putBoolean(STATE_PLAYING, playing);
        state.putInt(STATE_SPEED_PROGRESS, speedProgress);
        state.putInt(STATE_WAVE_STYLE, waveStyle.ordinal());
        state.putInt(STATE_WAVE_INTERVAL_DP, waveIntervalDp);
        state.putBoolean(STATE_WAVE_FILL, waveFill);
        state.putBoolean(STATE_WAVE_BOTTOM, waveBottomOrigin);
        state.putInt(STATE_ARC_MODE, arcMode.ordinal());
        state.putInt(STATE_ARC_COUNT, arcCount);
        state.putInt(STATE_ARC_SWEEP, arcSweepDeg);
        state.putInt(STATE_ARC_STROKE_PROGRESS, arcStrokeProgress);
        super.onSaveInstanceState(state);
    }

    private void restoreState(@NonNull Bundle state) {
        StageTab[] tabs = StageTab.values();
        Palette[] palettes = Palette.values();
        WaveStyle[] styles = WaveStyle.values();
        ArcMode[] modes = ArcMode.values();

        tab = tabs[clampIndex(state.getInt(STATE_TAB, StageTab.BOTH.ordinal()), tabs.length)];
        palette = palettes[clampIndex(state.getInt(STATE_PALETTE, Palette.TEAL.ordinal()), palettes.length)];
        playing = state.getBoolean(STATE_PLAYING, true);
        speedProgress = clamp(state.getInt(STATE_SPEED_PROGRESS, DEFAULT_SPEED_PROGRESS), 0, 27);
        waveStyle = styles[clampIndex(state.getInt(STATE_WAVE_STYLE, WaveStyle.RIPPLE.ordinal()), styles.length)];
        waveIntervalDp = clamp(state.getInt(STATE_WAVE_INTERVAL_DP, DEFAULT_INTERVAL_DP), MIN_INTERVAL_DP, MIN_INTERVAL_DP + 40);
        waveFill = state.getBoolean(STATE_WAVE_FILL, true);
        waveBottomOrigin = state.getBoolean(STATE_WAVE_BOTTOM, false);
        arcMode = modes[clampIndex(state.getInt(STATE_ARC_MODE, ArcMode.ROTATING_ARCS.ordinal()), modes.length)];
        arcCount = clamp(state.getInt(STATE_ARC_COUNT, DEFAULT_ARC_COUNT), 1, 5);
        arcSweepDeg = clamp(state.getInt(STATE_ARC_SWEEP, DEFAULT_SWEEP_DEG), MIN_SWEEP_DEG, 330);
        arcStrokeProgress = clamp(state.getInt(STATE_ARC_STROKE_PROGRESS, DEFAULT_STROKE_PROGRESS), 0, 16);
    }

    private void bindListeners() {
        binding.waveReset.setOnClickListener(v -> resetDefaults());

        binding.waveTabBoth.setOnClickListener(v -> switchTab(StageTab.BOTH));
        binding.waveTabWave.setOnClickListener(v -> switchTab(StageTab.WAVE));
        binding.waveTabArc.setOnClickListener(v -> switchTab(StageTab.ARC));

        binding.waveTogglePlay.setOnClickListener(v -> {
            playing = !playing;
            syncPlayback();
            renderPlaybackState();
        });

        binding.waveEmitPulse.setOnClickListener(v -> emitPulseForActiveTab());

        binding.waveColorTeal.setOnClickListener(v -> selectPalette(Palette.TEAL));
        binding.waveColorOcean.setOnClickListener(v -> selectPalette(Palette.OCEAN));
        binding.waveColorAmber.setOnClickListener(v -> selectPalette(Palette.AMBER));
        binding.waveColorViolet.setOnClickListener(v -> selectPalette(Palette.VIOLET));
        binding.waveColorCoral.setOnClickListener(v -> selectPalette(Palette.CORAL));

        binding.waveSpeedSeek.setOnSeekBarChangeListener(new SimpleSeekListener(progress -> {
            speedProgress = progress;
            float speed = currentSpeed();
            binding.waveView.setSpeed(speed);
            binding.arcView.setSpeed(speed);
            renderSpeedAndBadge();
        }));

        binding.waveStyleRipple.setOnClickListener(v -> selectWaveStyle(WaveStyle.RIPPLE));
        binding.waveStyleRing.setOnClickListener(v -> selectWaveStyle(WaveStyle.RING_ONLY));
        binding.waveStyleRadar.setOnClickListener(v -> selectWaveStyle(WaveStyle.RADAR));

        binding.waveIntervalSeek.setOnSeekBarChangeListener(new SimpleSeekListener(progress -> {
            waveIntervalDp = MIN_INTERVAL_DP + progress;
            binding.waveView.setWaveInterval(dpToPx(waveIntervalDp));
            binding.waveIntervalValue.setText(getString(R.string.wave_interval_value, waveIntervalDp));
        }));

        binding.waveFillSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (syncingControls) return;
            waveFill = isChecked;
            binding.waveView.setFillCircle(waveFill);
        });

        binding.waveOriginSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (syncingControls) return;
            waveBottomOrigin = isChecked;
            binding.waveView.setCenterAlign(!waveBottomOrigin);
        });

        binding.arcModeRings.setOnClickListener(v -> selectArcMode(ArcMode.EXPANDING_RINGS));
        binding.arcModeRotating.setOnClickListener(v -> selectArcMode(ArcMode.ROTATING_ARCS));
        binding.arcModeBreathing.setOnClickListener(v -> selectArcMode(ArcMode.BREATHING_ARC));
        binding.arcModeRadar.setOnClickListener(v -> selectArcMode(ArcMode.RADAR_SWEEP));

        binding.arcCountSeek.setOnSeekBarChangeListener(new SimpleSeekListener(progress -> {
            arcCount = progress + 1;
            binding.arcView.setRingCount(arcCount);
            binding.arcCountValue.setText(getString(R.string.arc_count_value, arcCount));
        }));

        binding.arcSweepSeek.setOnSeekBarChangeListener(new SimpleSeekListener(progress -> {
            arcSweepDeg = MIN_SWEEP_DEG + progress * 10;
            binding.arcView.setSweepAngle(arcSweepDeg);
            renderArcSweepLabel();
        }));

        binding.arcStrokeSeek.setOnSeekBarChangeListener(new SimpleSeekListener(progress -> {
            arcStrokeProgress = progress;
            float strokeDp = currentStrokeDp();
            binding.arcView.setStrokeWidthDp(strokeDp);
            binding.arcStrokeValue.setText(getString(R.string.arc_stroke_value, strokeDp));
        }));
    }

    private void switchTab(@NonNull StageTab target) {
        if (tab == target) return;
        tab = target;
        renderTabState();
        syncPlayback();
    }

    private void selectPalette(@NonNull Palette selected) {
        palette = selected;
        applyPaletteToViews();
        renderPaletteButtons();
    }

    private void selectWaveStyle(@NonNull WaveStyle style) {
        waveStyle = style;
        binding.waveView.setWaveStyle(waveStyle);
        renderWaveStyleButtons();
    }

    private void selectArcMode(@NonNull ArcMode mode) {
        arcMode = mode;
        binding.arcView.setArcMode(arcMode);
        renderArcModeButtons();
        renderArcSweepLabel();
    }

    private void emitPulseForActiveTab() {
        if (tab == StageTab.BOTH || tab == StageTab.WAVE) {
            binding.waveView.triggerCenterPulse();
        }
        if (tab == StageTab.BOTH || tab == StageTab.ARC) {
            binding.arcView.emitPulse();
        }
    }

    private void resetDefaults() {
        palette = Palette.TEAL;
        playing = true;
        speedProgress = DEFAULT_SPEED_PROGRESS;
        waveStyle = WaveStyle.RIPPLE;
        waveIntervalDp = DEFAULT_INTERVAL_DP;
        waveFill = true;
        waveBottomOrigin = false;
        arcMode = ArcMode.ROTATING_ARCS;
        arcCount = DEFAULT_ARC_COUNT;
        arcSweepDeg = DEFAULT_SWEEP_DEG;
        arcStrokeProgress = DEFAULT_STROKE_PROGRESS;

        binding.waveView.reset();
        binding.arcView.reset();
        applyAllToViews();
        renderUi();
        syncPlayback();
    }

    private void applyAllToViews() {
        applyPaletteToViews();
        float speed = currentSpeed();
        CircleWaveView wave = binding.waveView;
        wave.setSpeed(speed);
        wave.setWaveStyle(waveStyle);
        wave.setWaveInterval(dpToPx(waveIntervalDp));
        wave.setFillCircle(waveFill);
        wave.setCenterAlign(!waveBottomOrigin);

        ExpandingRingView arc = binding.arcView;
        arc.setSpeed(speed);
        arc.setArcMode(arcMode);
        arc.setRingCount(arcCount);
        arc.setSweepAngle(arcSweepDeg);
        arc.setStrokeWidthDp(currentStrokeDp());
    }

    private void applyPaletteToViews() {
        binding.waveView.setWaveColor(palette.primary);
        binding.waveView.setSecondaryColor(palette.secondary);
        binding.arcView.setRingColor(palette.primary);
        binding.arcView.setSecondaryColor(palette.secondary);
    }

    private void syncPlayback() {
        if (playing) {
            if (tab == StageTab.BOTH || tab == StageTab.WAVE) {
                binding.waveView.start();
            } else {
                binding.waveView.stop();
            }
            if (tab == StageTab.BOTH || tab == StageTab.ARC) {
                binding.arcView.start();
            } else {
                binding.arcView.cancel();
            }
        } else {
            binding.waveView.stop();
            binding.arcView.cancel();
        }
    }

    private void renderUi() {
        syncingControls = true;
        binding.waveSpeedSeek.setProgress(speedProgress);
        binding.waveIntervalSeek.setProgress(waveIntervalDp - MIN_INTERVAL_DP);
        binding.waveFillSwitch.setChecked(waveFill);
        binding.waveOriginSwitch.setChecked(waveBottomOrigin);
        binding.arcCountSeek.setProgress(arcCount - 1);
        binding.arcSweepSeek.setProgress((arcSweepDeg - MIN_SWEEP_DEG) / 10);
        binding.arcStrokeSeek.setProgress(arcStrokeProgress);
        syncingControls = false;

        binding.waveIntervalValue.setText(getString(R.string.wave_interval_value, waveIntervalDp));
        binding.arcCountValue.setText(getString(R.string.arc_count_value, arcCount));
        binding.arcStrokeValue.setText(getString(R.string.arc_stroke_value, currentStrokeDp()));

        renderTabState();
        renderPlaybackState();
        renderPaletteButtons();
        renderWaveStyleButtons();
        renderArcModeButtons();
        renderArcSweepLabel();
    }

    private void renderTabState() {
        styleSegmentButton(binding.waveTabBoth, tab == StageTab.BOTH);
        styleSegmentButton(binding.waveTabWave, tab == StageTab.WAVE);
        styleSegmentButton(binding.waveTabArc, tab == StageTab.ARC);

        boolean showWave = tab == StageTab.BOTH || tab == StageTab.WAVE;
        boolean showArc = tab == StageTab.BOTH || tab == StageTab.ARC;

        binding.wavePaneWave.setVisibility(showWave ? View.VISIBLE : View.GONE);
        binding.wavePaneArc.setVisibility(showArc ? View.VISIBLE : View.GONE);
        binding.wavePaneWaveLabel.setVisibility(tab == StageTab.BOTH ? View.VISIBLE : View.GONE);
        binding.wavePaneArcLabel.setVisibility(tab == StageTab.BOTH ? View.VISIBLE : View.GONE);
        binding.waveControlsGroup.setVisibility(showWave ? View.VISIBLE : View.GONE);
        binding.arcControlsGroup.setVisibility(showArc ? View.VISIBLE : View.GONE);

        if (tab == StageTab.BOTH) {
            binding.waveStageTitle.setText(R.string.wave_tab_both);
            binding.waveStageHint.setText(R.string.wave_stage_hint_both);
        } else if (tab == StageTab.WAVE) {
            binding.waveStageTitle.setText(R.string.wave_tab_wave);
            binding.waveStageHint.setText(R.string.wave_stage_hint_wave);
        } else {
            binding.waveStageTitle.setText(R.string.wave_tab_arc);
            binding.waveStageHint.setText(R.string.wave_stage_hint_arc);
        }
    }

    private void renderPlaybackState() {
        binding.waveTogglePlay.setText(playing ? R.string.wave_action_pause : R.string.wave_action_play);
        renderSpeedAndBadge();
    }

    private void renderSpeedAndBadge() {
        float speed = currentSpeed();
        binding.waveSpeedValue.setText(getString(R.string.wave_speed_value, speed));
        binding.waveStageBadge.setText(getString(
                playing ? R.string.wave_state_playing : R.string.wave_state_paused, speed));
    }

    private void renderPaletteButtons() {
        binding.wavePaletteName.setText(palette.label);
        stylePaletteButton(binding.waveColorTeal, Palette.TEAL, palette == Palette.TEAL);
        stylePaletteButton(binding.waveColorOcean, Palette.OCEAN, palette == Palette.OCEAN);
        stylePaletteButton(binding.waveColorAmber, Palette.AMBER, palette == Palette.AMBER);
        stylePaletteButton(binding.waveColorViolet, Palette.VIOLET, palette == Palette.VIOLET);
        stylePaletteButton(binding.waveColorCoral, Palette.CORAL, palette == Palette.CORAL);
    }

    private void renderWaveStyleButtons() {
        styleChipButton(binding.waveStyleRipple, waveStyle == WaveStyle.RIPPLE);
        styleChipButton(binding.waveStyleRing, waveStyle == WaveStyle.RING_ONLY);
        styleChipButton(binding.waveStyleRadar, waveStyle == WaveStyle.RADAR);

        boolean fillApplicable = waveStyle != WaveStyle.RING_ONLY;
        binding.waveFillSwitch.setEnabled(fillApplicable);
        binding.waveFillSwitch.setAlpha(fillApplicable ? 1f : 0.48f);
    }

    private void renderArcModeButtons() {
        styleChipButton(binding.arcModeRings, arcMode == ArcMode.EXPANDING_RINGS);
        styleChipButton(binding.arcModeRotating, arcMode == ArcMode.ROTATING_ARCS);
        styleChipButton(binding.arcModeBreathing, arcMode == ArcMode.BREATHING_ARC);
        styleChipButton(binding.arcModeRadar, arcMode == ArcMode.RADAR_SWEEP);
    }

    private void renderArcSweepLabel() {
        boolean sweepApplicable = arcMode != ArcMode.EXPANDING_RINGS;
        binding.arcSweepSeek.setEnabled(sweepApplicable);
        binding.arcSweepSeek.setAlpha(sweepApplicable ? 1f : 0.45f);
        if (sweepApplicable) {
            binding.arcSweepValue.setText(getString(R.string.arc_sweep_value, arcSweepDeg));
        } else {
            binding.arcSweepValue.setText(R.string.arc_sweep_full);
        }
    }

    private void styleSegmentButton(Button button, boolean active) {
        button.setSelected(active);
        if (active) {
            button.setBackgroundResource(R.drawable.radix_segment_active);
            button.setTextColor(ContextCompat.getColor(this, R.color.home_active));
        } else {
            button.setBackgroundColor(Color.TRANSPARENT);
            button.setTextColor(ContextCompat.getColor(this, R.color.home_muted));
        }
    }

    private void styleChipButton(Button button, boolean selected) {
        button.setSelected(selected);
        button.setTextColor(ContextCompat.getColor(this,
                selected ? R.color.home_active : R.color.notes_ink));
    }

    private void stylePaletteButton(Button button, Palette item, boolean selected) {
        button.setSelected(selected);
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{item.primary, item.secondary});
        drawable.setCornerRadius(dpToPx(12));
        if (selected) {
            drawable.setStroke(dpToPx(3), ContextCompat.getColor(this, R.color.notes_ink));
        }
        button.setBackground(drawable);
    }

    private float currentSpeed() {
        return Math.round((0.3f + speedProgress * 0.1f) * 10f) / 10f;
    }

    private float currentStrokeDp() {
        return 2.0f + arcStrokeProgress * 0.5f;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int clampIndex(int index, int size) {
        return index >= 0 && index < size ? index : 0;
    }

    private final class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        private final ProgressConsumer onChange;

        SimpleSeekListener(ProgressConsumer onChange) {
            this.onChange = onChange;
        }

        @Override
        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            if (syncingControls) return;
            onChange.onProgress(progress);
        }

        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {}

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {}
    }

    private interface ProgressConsumer {
        void onProgress(int progress);
    }
}
