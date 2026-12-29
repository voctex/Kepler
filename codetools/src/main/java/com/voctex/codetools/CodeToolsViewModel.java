package com.voctex.codetools;

import android.app.Application;
import android.graphics.Bitmap;
import android.net.Uri;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.google.zxing.WriterException;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 串行执行图片任务，配置变化时保留结果，不持有页面或相机引用。 */
public final class CodeToolsViewModel extends AndroidViewModel {
    interface Output {}
    record Preview(String text, boolean barcode, Bitmap image) implements Output {}
    record Scan(String text, String format) implements Output {}
    record Failure(int message) implements Output {}

    final MutableLiveData<Output> output = new MutableLiveData<>();
    final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    final MutableLiveData<Integer> saveMessage = new MutableLiveData<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    /** 保存应用上下文供系统文件选择器返回的 URI 使用。 */
    public CodeToolsViewModel(Application application) {
        super(application);
    }

    /** 保留输入中的有效空格，提示空值、条码格式不符或二维码过长。 */
    void generate(String text, boolean barcode) {
        if (text.trim().isEmpty()) {
            output.setValue(new Failure(R.string.codes_empty));
            return;
        }
        busy.setValue(true);
        worker.execute(() -> {
            try {
                var image = CodeImages.render(CodeCodec.encode(text, barcode));
                output.postValue(new Preview(text, barcode, image));
            } catch (WriterException | IllegalArgumentException error) {
                output.postValue(new Failure(barcode ? R.string.codes_invalid_barcode : R.string.codes_too_long));
            } finally {
                busy.postValue(false);
            }
        });
    }

    /** 读取用户选择的单张图片，区分文件无法读取和没有识别到码两种情况。 */
    void recognize(Uri uri) {
        busy.setValue(true);
        worker.execute(() -> {
            try {
                var result = CodeImages.read(getApplication().getContentResolver(), uri);
                if (result == null) output.postValue(new Failure(R.string.codes_not_found));
                else output.postValue(new Scan(result.getText(), result.getBarcodeFormat().name()));
            } catch (IOException | RuntimeException error) {
                output.postValue(new Failure(R.string.codes_read_error));
            } finally {
                busy.postValue(false);
            }
        });
    }

    /** 写入指定的原始码图，文件选择期间进程被回收时通过原文重建位图。 */
    void save(Uri uri, String text, boolean barcode) {
        var current = output.getValue();
        busy.setValue(true);
        worker.execute(() -> {
            try {
                Bitmap image = current instanceof Preview preview && preview.text().equals(text)
                        && preview.barcode() == barcode ? preview.image() : CodeImages.render(CodeCodec.encode(text, barcode));
                CodeImages.save(getApplication().getContentResolver(), uri, image);
                saveMessage.postValue(R.string.codes_saved);
            } catch (WriterException | IOException | RuntimeException error) {
                saveMessage.postValue(R.string.codes_save_error);
            } finally {
                busy.postValue(false);
            }
        });
    }

    /** 页面永久离开时释放线程，允许已确认的文件写入结束。 */
    @Override protected void onCleared() {
        worker.shutdown();
    }
}
