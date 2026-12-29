package com.voctex.codetools;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Size;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraInfoUnavailableException;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.CameraState;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.core.TorchState;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;

import com.google.zxing.PlanarYUVLuminanceSource;
import com.voctex.codetools.databinding.CodesScanBinding;

import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** 相机只在扫码页可见时工作，图像帧在本机识别后立即释放。 */
public final class ScanActivity extends AppCompatActivity {
    static final String FORMAT = "format";
    static final int CAMERA_ERROR = RESULT_FIRST_USER;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final CodeCodec reader = new CodeCodec();
    private CodesScanBinding binding;
    private ImageAnalysis analysis;
    private byte[] luminance;
    private boolean finished;

    /** 校验相机权限，并在 CameraX 初始化完成后连接预览。 */
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = CodesScanBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.codesToolbar.setNavigationOnClickListener(v -> finish());
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraFailed();
            return;
        }
        var provider = ProcessCameraProvider.getInstance(this);
        provider.addListener(() -> {
            if (isFinishing() || isDestroyed()) return;
            try {
                startCamera(provider.get());
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                cameraFailed();
            } catch (ExecutionException | CameraInfoUnavailableException | RuntimeException error) {
                cameraFailed();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    /** 保留最新的 1080p 原始帧，由读码器处理方向，避免旋转整帧 YUV。 */
    private void startCamera(ProcessCameraProvider provider) throws CameraInfoUnavailableException {
        var selector = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                ? CameraSelector.DEFAULT_BACK_CAMERA : CameraSelector.DEFAULT_FRONT_CAMERA;
        var preview = new Preview.Builder().build();
        preview.setSurfaceProvider(binding.codesCamera.getSurfaceProvider());
        var resolution = new ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(new ResolutionStrategy(new Size(1920, 1080),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER))
                .build();
        analysis = new ImageAnalysis.Builder()
                .setResolutionSelector(resolution)
                .setOutputImageRotationEnabled(false)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();
        analysis.setAnalyzer(worker, this::analyze);
        var camera = provider.bindToLifecycle(this, selector, preview, analysis);
        bindCameraControls(camera);
    }

    /** 启动时保留相机的连续自动对焦，用户点按时才发起单次对焦。 */
    private void bindCameraControls(Camera camera) {
        var info = camera.getCameraInfo();
        var view = binding.codesCamera;
        view.setOnClickListener(v -> focusCenter(camera));
        info.getZoomState().observe(this, zoom -> {
            boolean supported = zoom.getMaxZoomRatio() >= 2f && zoom.getMinZoomRatio() <= 1f;
            binding.codesZoom.setVisibility(supported ? View.VISIBLE : View.GONE);
            boolean enlarged = zoom.getZoomRatio() >= 1.5f;
            binding.codesZoom.setText(enlarged ? R.string.codes_zoom_reset : R.string.codes_zoom_in);
            binding.codesZoom.setOnClickListener(v ->
                    camera.getCameraControl().setZoomRatio(enlarged ? 1f : 2f));
        });
        info.getCameraState().observe(this, state -> {
            if (state.getError() != null && state.getError().getType() == CameraState.ErrorType.CRITICAL) {
                cameraFailed();
            }
        });
        if (info.hasFlashUnit()) {
            var torch = binding.codesTorch;
            torch.setVisibility(View.VISIBLE);
            info.getTorchState().observe(this, value -> torch.setText(value == TorchState.ON
                    ? R.string.codes_torch_off : R.string.codes_torch_on));
            torch.setOnClickListener(v -> camera.getCameraControl().enableTorch(
                    !Integer.valueOf(TorchState.ON).equals(info.getTorchState().getValue())));
        }
    }

    /** 手动对焦取景框中心，一秒后交还连续自动对焦，便于移动手机重新取景。 */
    private void focusCenter(Camera camera) {
        var view = binding.codesCamera;
        if (view.getWidth() == 0 || view.getHeight() == 0) return;
        var center = view.getMeteringPointFactory().createPoint(view.getWidth() / 2f, view.getHeight() / 2f);
        var action = new FocusMeteringAction.Builder(center,
                FocusMeteringAction.FLAG_AF | FocusMeteringAction.FLAG_AE)
                .setAutoCancelDuration(1, TimeUnit.SECONDS).build();
        if (!camera.getCameraInfo().isFocusMeteringSupported(action)) return;
        camera.getCameraControl().startFocusAndMetering(action);
        binding.codesFrame.setAlpha(0.4f);
        binding.codesFrame.animate().alpha(1f).setDuration(350).start();
    }

    /** 只读取原始亮度平面。完成解码后归还当前帧，让 CameraX 跳过积压画面。 */
    private void analyze(ImageProxy frame) {
        try {
            int width = frame.getWidth();
            int height = frame.getHeight();
            var plane = frame.getPlanes()[0];
            if (luminance == null || luminance.length != width * height) luminance = new byte[width * height];
            copyLuminance(plane.getBuffer(), plane.getRowStride(), width, height, luminance);
            var result = reader.decodeFrame(new PlanarYUVLuminanceSource(luminance, width, height,
                    0, 0, width, height, false), frame.getImageInfo().getRotationDegrees());
            if (result != null) runOnUiThread(() -> {
                if (finished || isFinishing() || isDestroyed()) return;
                finished = true;
                analysis.clearAnalyzer();
                setResult(RESULT_OK, new Intent().putExtra(Intent.EXTRA_TEXT, result.getText())
                        .putExtra(FORMAT, result.getBarcodeFormat().name()));
                finish();
            });
        } finally {
            frame.close();
        }
    }

    /** 连续亮度平面一次复制，有行尾填充时按有效宽度逐行读取。 */
    static void copyLuminance(ByteBuffer source, int stride, int width, int height, byte[] target) {
        if (stride == width) {
            source.get(target, 0, width * height);
            return;
        }
        int start = source.position();
        for (int y = 0; y < height; y++) {
            source.position(start + y * stride);
            source.get(target, y * width, width);
        }
    }

    /** 无可用镜头或初始化失败时通知工具页，用户仍可选择图片。 */
    private void cameraFailed() {
        if (finished || isFinishing() || isDestroyed()) return;
        finished = true;
        setResult(CAMERA_ERROR);
        finish();
    }

    /** 停止接收新帧，CameraX 随 Activity 生命周期释放绑定的设备。 */
    @Override protected void onDestroy() {
        if (analysis != null) analysis.clearAnalyzer();
        worker.shutdown();
        super.onDestroy();
    }
}
