package com.voctex.codetools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Activity;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Looper;
import android.view.View;

import com.voctex.codetools.databinding.CodesToolsBinding;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37}, qualifiers = "zh-rCN")
public class CodeToolsTest {
    /** 使用原生渲染从 PNG 重新读取两种码，并识别旋转的条形码。 */
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test public void pngRoundTripAndRotation() throws Exception {
        var context = RuntimeEnvironment.getApplication();
        var resolver = context.getContentResolver();
        var uri = Uri.fromFile(new File(context.getCacheDir(), "roundtrip.png"));
        for (boolean barcode : new boolean[]{true, false}) {
            var content = barcode ? "KEPLER-003" : "你好，世界！";
            var image = CodeImages.render(CodeCodec.encode(content, barcode));
            CodeImages.save(resolver, uri, image);
            assertEquals(content, CodeImages.read(resolver, uri).getText());
            if (barcode) {
                var rotation = new Matrix();
                rotation.postRotate(90);
                var rotated = Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), rotation, false);
                assertEquals(content, CodeImages.recognize(rotated).getText());
            }
        }
        assertNull(CodeImages.recognize(Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)));
    }

    /** 检查生成页默认模式、条码错误提示、预览和横竖屏重建后的状态。 */
    @Test @Config(qualifiers = "zh-rCN-night")
    public void generatorRetainsPreviewAndSelection() throws Exception {
        try (var controller = Robolectric.buildActivity(CodeToolsActivity.class).setup()) {
            var page = bind(controller.get());
            assertTrue(page.codesQr.isChecked());
            assertNull(shadowOf(controller.get()).getLastRequestedPermission());
            page.codesGenerate.performClick();
            assertNotNull(page.codesInputLayout.getError());
            page.codesBarcode.performClick();
            page.codesInput.setText("测试");
            page.codesGenerate.performClick();
            awaitIdle(page);
            assertNotNull(page.codesInputLayout.getError());
            page.codesInput.setText("Kepler-007");
            page.codesGenerate.performClick();
            awaitIdle(page);
            assertNull(page.codesInputLayout.getError());
            assertEquals(View.VISIBLE, page.codesOutput.getVisibility());
            assertNotNull(page.codesImage.getDrawable());
            controller.recreate();
            page = bind(controller.get());
            assertTrue(page.codesBarcode.isChecked());
            assertEquals("Kepler-007", page.codesContent.getText().toString());
            assertTrue(page.codesInputLayout.getHelperText().toString().contains("128"));
            assertNotNull(page.codesImage.getDrawable());
            page.codesSave.performClick();
            Intent save = shadowOf(controller.get()).getNextStartedActivity();
            assertEquals(Intent.ACTION_CREATE_DOCUMENT, save.getAction());
            assertEquals("image/png", save.getType());
        }
    }

    /** 从生成按钮开始，通过系统保存与选图回调完成一次离线识别。 */
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void savedImageCanBePickedAndRecognized() throws Exception {
        try (var controller = Robolectric.buildActivity(CodeToolsActivity.class).setup()) {
            var activity = controller.get();
            var page = bind(activity);
            String content = "Kepler 测试 0123";
            page.codesInput.setText(content);
            page.codesGenerate.performClick();
            awaitIdle(page);
            var file = new File(activity.getCacheDir(), "picked-code.png");
            var response = new Intent().setData(Uri.fromFile(file));
            page.codesSave.performClick();
            var host = shadowOf(activity);
            host.receiveResult(host.getNextStartedActivity(), Activity.RESULT_OK, response);
            shadowOf(Looper.getMainLooper()).idle();
            awaitIdle(page);
            assertTrue(file.length() > 0);
            page.codesClose.performClick();
            page.codesGallery.performClick();
            host.receiveResult(host.getNextStartedActivity(), Activity.RESULT_OK, response);
            shadowOf(Looper.getMainLooper()).idle();
            awaitIdle(page);
            assertEquals(View.VISIBLE, page.codesResultActions.getVisibility());
            assertEquals(content, page.codesContent.getText().toString());
            assertNull(host.getLastRequestedPermission());
        }
    }

    /** 模拟相机返回的网址，确认不会打开链接，允许复制和填入生成器。 */
    @Test public void scanShowsTextWithoutOpeningIt() {
        try (var controller = Robolectric.buildActivity(CodeToolsActivity.class).setup()) {
            var activity = controller.get();
            var page = bind(activity);
            shadowOf(activity.getApplication()).grantPermissions(Manifest.permission.CAMERA);
            page.codesScan.performClick();
            shadowOf(Looper.getMainLooper()).idle();
            Intent scan = shadowOf(activity).peekNextStartedActivity();
            assertEquals(ScanActivity.class.getName(), scan.getComponent().getClassName());
            String content = "https://example.org/hello";
            shadowOf(activity).receiveResult(scan, Activity.RESULT_OK, new Intent()
                    .putExtra(Intent.EXTRA_TEXT, content).putExtra(ScanActivity.FORMAT, "QR_CODE"));
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(content, page.codesContent.getText().toString());
            assertEquals(scan, shadowOf(activity).getNextStartedActivity());
            assertNull(shadowOf(activity).getNextStartedActivity());
            page.codesCopy.performClick();
            assertEquals(content, activity.getSystemService(ClipboardManager.class)
                    .getPrimaryClip().getItemAt(0).getText().toString());
            page.codesReuse.performClick();
            assertEquals(content, page.codesInput.getText().toString());
            assertEquals(View.GONE, page.codesOutput.getVisibility());
        }
    }

    /** 拒绝相机权限时不进入扫描页，仍能选择图片和生成码图。 */
    @Test public void deniedCameraDoesNotBlockOtherActions() {
        try (var controller = Robolectric.buildActivity(CodeToolsActivity.class).setup()) {
            var activity = controller.get();
            var page = bind(activity);
            shadowOf(activity.getApplication()).denyPermissions(Manifest.permission.CAMERA);
            page.codesScan.performClick();
            shadowOf(Looper.getMainLooper()).idle();
            var request = shadowOf(activity).getLastRequestedPermission();
            assertEquals(Manifest.permission.CAMERA, request.requestedPermissions[0]);
            activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, new int[]{-1});
            shadowOf(Looper.getMainLooper()).idle();
            assertTrue(ShadowDialog.getLatestDialog().isShowing());
            ShadowDialog.getLatestDialog().dismiss();
            assertFalse(activity.isFinishing());
            assertTrue(page.codesGenerate.isEnabled());
            page.codesGallery.performClick();
            assertEquals(Intent.ACTION_GET_CONTENT, shadowOf(activity).getNextStartedActivity().getAction());
        }
    }

    /** 读取已完成布局的工具页面控件。 */
    private CodesToolsBinding bind(CodeToolsActivity activity) {
        shadowOf(Looper.getMainLooper()).idle();
        return CodesToolsBinding.bind(activity.<android.view.ViewGroup>findViewById(android.R.id.content).getChildAt(0));
    }

    /** 在超时时间内等待后台编码并分发主线程上的状态。 */
    private void awaitIdle(CodesToolsBinding page) throws InterruptedException {
        for (int i = 0; i < 500 && !page.codesGenerate.isEnabled(); i++) {
            Thread.sleep(10);
            shadowOf(Looper.getMainLooper()).idle();
        }
        assertTrue(page.codesGenerate.isEnabled());
    }
}
