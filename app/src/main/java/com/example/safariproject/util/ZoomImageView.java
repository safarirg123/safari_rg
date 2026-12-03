package com.example.safariproject.util;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageView;

/**
 * תמונה שאפשר להגדיל בצביטה (pinch), להזיז באצבע ולהגדיל/להקטין בלחיצה כפולה.
 * משמשת להצגת מפות הספארי.
 */
public class ZoomImageView extends AppCompatImageView {
    private static final float MAX_ZOOM = 6f;

    private final Matrix matrix = new Matrix();
    private final float[] values = new float[9];
    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;
    private float minScale = 1f;
    private ValueAnimator animator;

    /** נקודה להתמקד בה אחרי שהתמונה נטענת (כשבר 0..1), או -1 אם אין */
    private float pendingFocusX = -1, pendingFocusY = -1, pendingZoom = 1f;

    public ZoomImageView(Context context) {
        this(context, null);
    }

    public ZoomImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.MATRIX);
        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector d) {
                float scale = currentScale();
                float factor = d.getScaleFactor();
                float target = Math.max(minScale, Math.min(minScale * MAX_ZOOM, scale * factor));
                factor = target / scale;
                matrix.postScale(factor, factor, d.getFocusX(), d.getFocusY());
                clampAndApply();
                return true;
            }
        });
        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(@NonNull MotionEvent e) {
                if (animator != null)
                    animator.cancel();
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent e1, @NonNull MotionEvent e2, float dx, float dy) {
                matrix.postTranslate(-dx, -dy);
                clampAndApply();
                return true;
            }

            @Override
            public boolean onDoubleTap(@NonNull MotionEvent e) {
                float scale = currentScale();
                float target = scale > minScale * 1.5f ? minScale : minScale * 3f;
                animateZoom(target / scale, e.getX(), e.getY());
                return true;
            }
        });
    }

    @Override
    public void setImageBitmap(Bitmap bm) {
        super.setImageBitmap(bm);
        post(this::fitToView);
    }

    /**
     * מגדיל את המפה ומתמקד בנקודה (x,y כשבר מרוחב/גובה התמונה).
     * zoom = פי כמה להגדיל ביחס לתמונה המלאה.
     */
    public void focusOn(float fx, float fy, float zoom) {
        pendingFocusX = fx;
        pendingFocusY = fy;
        pendingZoom = zoom;
        if (getDrawable() != null && getWidth() > 0)
            post(this::applyPendingFocus);
    }

    /** מחזיר את התצוגה לתמונה המלאה */
    public void resetZoom() {
        pendingFocusX = pendingFocusY = -1;
        fitToView();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (getDrawable() == null)
            return false;
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        // לא לתת ל-ScrollView/ViewPager לגנוב את התנועה
        getParent().requestDisallowInterceptTouchEvent(true);
        return true;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fitToView();
    }

    private void fitToView() {
        if (getDrawable() == null || getWidth() == 0 || getHeight() == 0)
            return;
        float dw = getDrawable().getIntrinsicWidth(), dh = getDrawable().getIntrinsicHeight();
        minScale = Math.min(getWidth() / dw, getHeight() / dh);
        matrix.reset();
        matrix.postScale(minScale, minScale);
        matrix.postTranslate((getWidth() - dw * minScale) / 2f, (getHeight() - dh * minScale) / 2f);
        setImageMatrix(matrix);
        applyPendingFocus();
    }

    private void applyPendingFocus() {
        if (pendingFocusX < 0 || getDrawable() == null || getWidth() == 0)
            return;
        float dw = getDrawable().getIntrinsicWidth(), dh = getDrawable().getIntrinsicHeight();
        float scale = minScale * pendingZoom;
        matrix.reset();
        matrix.postScale(scale, scale);
        matrix.postTranslate(getWidth() / 2f - pendingFocusX * dw * scale,
                getHeight() / 2f - pendingFocusY * dh * scale);
        clampAndApply();
    }

    private void animateZoom(float factor, float px, float py) {
        if (animator != null)
            animator.cancel();
        final Matrix start = new Matrix(matrix);
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(250);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            float f = 1f + (factor - 1f) * (float) a.getAnimatedValue();
            matrix.set(start);
            matrix.postScale(f, f, px, py);
            clampAndApply();
        });
        animator.start();
    }

    private float currentScale() {
        matrix.getValues(values);
        return values[Matrix.MSCALE_X];
    }

    /** לא נותן להזיז את התמונה מחוץ למסך; אם היא קטנה מהמסך - ממרכז אותה. */
    private void clampAndApply() {
        if (getDrawable() == null)
            return;
        RectF r = new RectF(0, 0, getDrawable().getIntrinsicWidth(), getDrawable().getIntrinsicHeight());
        matrix.mapRect(r);
        float dx = 0, dy = 0;
        if (r.width() <= getWidth())
            dx = (getWidth() - r.width()) / 2f - r.left;
        else if (r.left > 0)
            dx = -r.left;
        else if (r.right < getWidth())
            dx = getWidth() - r.right;
        if (r.height() <= getHeight())
            dy = (getHeight() - r.height()) / 2f - r.top;
        else if (r.top > 0)
            dy = -r.top;
        else if (r.bottom < getHeight())
            dy = getHeight() - r.bottom;
        matrix.postTranslate(dx, dy);
        setImageMatrix(matrix);
    }
}
