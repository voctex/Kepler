package com.voctex.codetools;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.BitMatrix;

import java.io.IOException;

/** 在工作线程渲染、读写图片，仅读写用户通过系统选择器指定的 URI。 */
final class CodeImages {
    /** 按原始像素生成纯黑白位图，避免抗锯齿模糊条码边缘。 */
    static Bitmap render(BitMatrix matrix) {
        int width = matrix.getWidth();
        int height = matrix.getHeight();
        var image = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);
        int[] row = new int[width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) row[x] = matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF;
            image.setPixels(row, 0, width, 0, y, width, 1);
        }
        return image;
    }

    /** 以 PNG 格式保存码图，写入失败时通知调用方。 */
    static void save(ContentResolver resolver, Uri uri, Bitmap image) throws IOException {
        try (var out = resolver.openOutputStream(uri)) {
            if (out == null || !image.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw new IOException("Cannot write PNG");
            }
        }
    }

    /** 两次打开图片流，先检查尺寸再按最长边采样，限制高分辨率照片的内存占用。 */
    static Result read(ContentResolver resolver, Uri uri) throws IOException {
        var options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (var stream = resolver.openInputStream(uri)) {
            BitmapFactory.decodeStream(stream, null, options);
        }
        if (options.outWidth < 1 || options.outHeight < 1) throw new IOException("Invalid image");
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 2048) {
            options.inSampleSize *= 2;
        }
        try (var stream = resolver.openInputStream(uri)) {
            Bitmap image = BitmapFactory.decodeStream(stream, null, options);
            if (image == null) throw new IOException("Cannot decode image");
            return recognize(image);
        }
    }

    /** 首次识别失败时只旋转单通道亮度数据，降低竖向条形码重试时的内存开销。 */
    static Result recognize(Bitmap image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixels(pixels, 0, width, 0, 0, width, height);
        var reader = new CodeCodec();
        var source = new RGBLuminanceSource(width, height, pixels);
        var result = reader.decode(source);
        if (result != null) return result;
        byte[] luminance = source.getMatrix();
        byte[] rotated = new byte[luminance.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) rotated[x * height + height - 1 - y] = luminance[y * width + x];
        }
        return reader.decode(new PlanarYUVLuminanceSource(rotated, height, width, 0, 0, height, width, false));
    }
}
