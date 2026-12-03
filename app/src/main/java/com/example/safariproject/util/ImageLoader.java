package com.example.safariproject.util;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;

import com.example.safariproject.R;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * טוען תמונות גדולות (כמו splash_*.png בגודל 1080x1920) בגודל מוקטן וברקע,
 * כדי לא לחסום את המסך ולא לגרום ל-OutOfMemory כשמציגים הרבה תמונות.
 */
public final class ImageLoader {
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(
            (int) (Runtime.getRuntime().maxMemory() / 8)) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private ImageLoader() {
    }

    /**
     * מציג את תמונת החיה, או - אם אין לה תמונה (imageRes = 0) - סמל כף רגל על רקע בצבע האזור.
     */
    public static void loadOrPlaceholder(ImageView target, @DrawableRes int resId, int reqWidthPx, int reqHeightPx,
                                         int placeholderColor, float cornerRadiusPx) {
        if (resId != 0) {
            target.setScaleType(ImageView.ScaleType.CENTER_CROP);
            load(target, resId, reqWidthPx, reqHeightPx);
            return;
        }
        target.setTag(null);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(placeholderColor);
        bg.setCornerRadius(cornerRadiusPx);
        target.setBackground(bg);
        target.setScaleType(ImageView.ScaleType.CENTER);
        target.setImageResource(R.drawable.ic_paw);
    }

    public static void load(ImageView target, @DrawableRes int resId, int reqWidthPx, int reqHeightPx) {
        final String key = resId + "_" + reqWidthPx + "x" + reqHeightPx;
        target.setTag(key);
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }
        target.setImageDrawable(null);
        final Resources res = target.getResources();
        EXECUTOR.execute(() -> {
            Bitmap bitmap = decodeSampled(res, resId, reqWidthPx, reqHeightPx);
            if (bitmap == null)
                return;
            CACHE.put(key, bitmap);
            MAIN.post(() -> {
                // ייתכן שה-ImageView כבר שויך לתמונה אחרת בינתיים
                if (key.equals(target.getTag()))
                    target.setImageBitmap(bitmap);
            });
        });
    }

    private static Bitmap decodeSampled(Resources res, int resId, int reqWidth, int reqHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        options.inScaled = false;
        BitmapFactory.decodeResource(res, resId, options);

        int sample = 1;
        while (options.outWidth / (sample * 2) >= reqWidth && options.outHeight / (sample * 2) >= reqHeight)
            sample *= 2;

        options.inJustDecodeBounds = false;
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeResource(res, resId, options);
    }
}
