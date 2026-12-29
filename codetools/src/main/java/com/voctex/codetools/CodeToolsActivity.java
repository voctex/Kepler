package com.voctex.codetools;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.voctex.codetools.CodeToolsViewModel.Failure;
import com.voctex.codetools.CodeToolsViewModel.Output;
import com.voctex.codetools.CodeToolsViewModel.Preview;
import com.voctex.codetools.CodeToolsViewModel.Scan;
import com.voctex.codetools.databinding.CodesToolsBinding;

/** 模块唯一对宿主开放的入口，管理生成、扫描及系统文件选择。 */
public final class CodeToolsActivity extends AppCompatActivity {
    private CodesToolsBinding binding;
    private CodeToolsViewModel model;
    private String pendingText;
    private boolean pendingBarcode;

    private final ActivityResultLauncher<Intent> scanner = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (result.getResultCode() == RESULT_OK && data != null) {
                    model.output.setValue(new Scan(data.getStringExtra(Intent.EXTRA_TEXT),
                            data.getStringExtra(ScanActivity.FORMAT)));
                } else if (result.getResultCode() == ScanActivity.CAMERA_ERROR) {
                    message(R.string.codes_camera_error);
                }
            });
    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) scanner.launch(new Intent(this, ScanActivity.class));
                else showPermissionHelp();
            });
    private final ActivityResultLauncher<String> gallery = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) model.recognize(uri);
            });
    private final ActivityResultLauncher<String> saveFile = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("image/png"), uri -> {
                if (uri != null && pendingText != null) model.save(uri, pendingText, pendingBarcode);
                pendingText = null;
            });

    /** 绑定工具栏、格式切换、图片读写和结果展示，仅在点击扫码时申请权限。 */
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = CodesToolsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        model = new ViewModelProvider(this, new ViewModelProvider.AndroidViewModelFactory(
                getApplication())).get(CodeToolsViewModel.class);
        if (state != null) {
            pendingText = state.getString("pendingText");
            pendingBarcode = state.getBoolean("pendingBarcode");
        }
        binding.codesToolbar.setNavigationOnClickListener(v -> finish());
        binding.codesScan.setOnClickListener(v -> permission.launch(Manifest.permission.CAMERA));
        binding.codesGallery.setOnClickListener(v -> launchPicker(gallery, "image/*"));
        binding.codesFormats.addOnButtonCheckedListener((group, id, checked) -> {
            if (checked) binding.codesInputLayout.setHelperText(getString(id == R.id.codes_barcode
                    ? R.string.codes_bar_help : R.string.codes_qr_help));
        });
        binding.codesGenerate.setOnClickListener(v -> {
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(v.getWindowToken(), 0);
            model.generate(binding.codesInput.getText().toString(), binding.codesBarcode.isChecked());
        });
        binding.codesClose.setOnClickListener(v -> model.output.setValue(null));
        binding.codesCopy.setOnClickListener(v -> {
            var clip = ClipData.newPlainText(getString(R.string.codes_title), binding.codesContent.getText().toString());
            getSystemService(ClipboardManager.class).setPrimaryClip(clip);
            if (Build.VERSION.SDK_INT < 33) message(R.string.codes_copied);
        });
        binding.codesReuse.setOnClickListener(v -> {
            binding.codesInput.setText(binding.codesContent.getText().toString());
            binding.codesFormats.check(R.id.codes_qr);
            model.output.setValue(null);
            binding.codesInput.requestFocus();
        });
        binding.codesSave.setOnClickListener(v -> {
            if (model.output.getValue() instanceof Preview preview) {
                pendingText = preview.text();
                pendingBarcode = preview.barcode();
                launchPicker(saveFile, pendingBarcode ? "barcode.png" : "qrcode.png");
            }
        });
        model.output.observe(this, this::display);
        model.busy.observe(this, busy -> {
            binding.codesBusy.setVisibility(busy ? View.VISIBLE : View.GONE);
            binding.codesScan.setEnabled(!busy);
            binding.codesGallery.setEnabled(!busy);
            binding.codesSave.setEnabled(!busy);
            binding.codesGenerate.setEnabled(!busy);
        });
        model.saveMessage.observe(this, id -> {
            if (id != null) {
                message(id);
                model.saveMessage.setValue(null);
            }
        });
    }

    /** 仅保存待写入文件的原文及格式，避免将大位图放入系统状态。 */
    @Override protected void onSaveInstanceState(@NonNull Bundle state) {
        state.putString("pendingText", pendingText);
        state.putBoolean("pendingBarcode", pendingBarcode);
        super.onSaveInstanceState(state);
    }

    /** 打开系统图片或文件选择器，在精简系统缺少对应应用时提示用户。 */
    private void launchPicker(ActivityResultLauncher<String> picker, String argument) {
        try {
            picker.launch(argument);
        } catch (ActivityNotFoundException error) {
            message(R.string.codes_no_picker);
        }
    }

    /** 权限拒绝后保留本地工具，无法再弹出权限请求时提供设置入口。 */
    private void showPermissionHelp() {
        var dialog = new AlertDialog.Builder(this).setMessage(R.string.codes_permission)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.codes_gallery, (d, i) -> launchPicker(gallery, "image/*"));
        if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            dialog.setNeutralButton(R.string.codes_settings, (d, i) -> startActivity(new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
        }
        dialog.show();
    }

    /** 展示生成快照或可选择的识别原文，识别出的网址不会自动打开。 */
    private void display(Output output) {
        binding.codesImage.setImageBitmap(null);
        binding.codesOutput.setVisibility(View.GONE);
        binding.codesInputLayout.setError(null);
        if (output == null) return;
        if (output instanceof Failure failure) {
            int id = failure.message();
            if (id == R.string.codes_read_error || id == R.string.codes_not_found) {
                message(id);
                model.output.setValue(null);
            } else {
                binding.codesInputLayout.setError(getString(id));
                binding.codesInput.requestFocus();
            }
            return;
        }
        boolean generated = output instanceof Preview;
        binding.codesOutput.setVisibility(View.VISIBLE);
        binding.codesSave.setVisibility(generated ? View.VISIBLE : View.GONE);
        binding.codesImage.setVisibility(generated ? View.VISIBLE : View.GONE);
        binding.codesResultActions.setVisibility(generated ? View.GONE : View.VISIBLE);
        binding.codesContent.setMaxLines(generated ? 2 : Integer.MAX_VALUE);
        binding.codesContent.setEllipsize(generated ? TextUtils.TruncateAt.END : null);
        if (output instanceof Preview preview) {
            binding.codesHeading.setText(getString(R.string.codes_preview,
                    getString(preview.barcode() ? R.string.codes_barcode : R.string.codes_qr)));
            binding.codesImage.setImageBitmap(preview.image());
            binding.codesContent.setText(preview.text());
        } else if (output instanceof Scan scan) {
            binding.codesHeading.setText(getString(R.string.codes_result, scan.format().replace('_', ' ')));
            binding.codesContent.setText(scan.text());
        }
        binding.codesScroll.post(() -> binding.codesScroll.scrollTo(0, 0));
    }

    /** 用本地化短消息报告系统操作结果。 */
    private void message(int id) {
        Toast.makeText(this, id, Toast.LENGTH_LONG).show();
    }
}
