// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import org.openbookreader.core.PageTurn;

import java.util.ArrayList;
import java.util.List;

/**
 * One page, full screen. Pinch, double-tap or +/- to zoom; drag to move; swipe to turn (direction per book);
 * tap for menu. Zoom is kept on page turn; new pages start at the top, right side first for RTL (F3.6).
 */
public class PageView extends View {
    public interface Listener {
        void onTurn(PageTurn.Result r);
        void onTap();
        void onZoomChanged(float zoom);
    }

    public static final float MAX_ZOOM = 5f;
    private Bitmap bmp;
    private final Matrix m = new Matrix();
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private float zoom = 1f, tx = 0f, ty = 0f;
    private Listener listener;
    private final ScaleGestureDetector scaleDet;
    private final GestureDetector gestDet;
    private boolean scaling = false, rtl = true;
    private boolean leftEdgeAtDown, rightEdgeAtDown;
    private ValueAnimator anim;

    public PageView(Context c) {
        super(c);
        setFocusable(true);
        scaleDet = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScaleBegin(ScaleGestureDetector d) { scaling = true; stopAnim(); return true; }
            @Override public boolean onScale(ScaleGestureDetector d) { applyZoom(zoom * d.getScaleFactor(), d.getFocusX(), d.getFocusY()); return true; }
            @Override public void onScaleEnd(ScaleGestureDetector d) { notifyZoom(); }
        });
        gestDet = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) {
                stopAnim();
                float mx = maxX();
                leftEdgeAtDown = tx >= mx - 2;
                rightEdgeAtDown = tx <= -mx + 2;
                return true;
            }
            @Override public boolean onSingleTapConfirmed(MotionEvent e) { if (listener != null) listener.onTap(); return true; }
            @Override public boolean onDoubleTap(MotionEvent e) {
                if (zoom > 1.2f) animateZoomTo(1f, getWidth() / 2f, getHeight() / 2f);
                else animateZoomTo(2.2f, e.getX(), e.getY());
                return true;
            }
            @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                if (scaling) return true;
                tx -= dx; ty -= dy; clamp(); invalidate();
                return true;
            }
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (scaling || e1 == null || listener == null) return false;
                PageTurn.Result r = PageTurn.decide(rtl, e2.getX() - e1.getX(), e2.getY() - e1.getY(), getWidth(),
                        zoom > 1.05f, leftEdgeAtDown, rightEdgeAtDown);
                if (r == PageTurn.Result.NONE) return false;
                listener.onTurn(r);
                return true;
            }
        });
    }

    public void setListener(Listener l) { listener = l; }
    public void setRtl(boolean r) { rtl = r; }
    public float getZoom() { return zoom; }
    public Bitmap getBitmap() { return bmp; }

    public void setNight(boolean night) {
        if (night) {
            paint.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                    -0.85f, 0, 0, 0, 230, 0, -0.85f, 0, 0, 220, 0, 0, -0.85f, 0, 190, 0, 0, 0, 1, 0})));
        } else paint.setColorFilter(null);
        invalidate();
    }

    public void showNewPage(Bitmap b) {
        stopAnim();
        bmp = b;
        tx = rtl ? -Float.MAX_VALUE : Float.MAX_VALUE;
        ty = Float.MAX_VALUE;
        clamp();
        invalidate();
    }

    public void replaceBitmap(Bitmap b) { bmp = b; clamp(); invalidate(); }

    public void zoomIn() { animateZoomTo(Math.min(MAX_ZOOM, zoom * 1.5f), getWidth() / 2f, getHeight() / 2f); }
    public void zoomOut() { animateZoomTo(Math.max(1f, zoom / 1.5f), getWidth() / 2f, getHeight() / 2f); }
    public void fit() { animateZoomTo(1f, getWidth() / 2f, getHeight() / 2f); }

    private float baseScale() {
        if (bmp == null || getWidth() == 0) return 1f;
        float sw = getWidth() / (float) bmp.getWidth(), sh = getHeight() / (float) bmp.getHeight();
        return getWidth() > getHeight() ? sw : Math.min(sw, sh);
    }

    private void applyZoom(float nz, float fx, float fy) {
        nz = Math.max(1f, Math.min(MAX_ZOOM, nz));
        float r = nz / zoom;
        float cx = getWidth() / 2f + tx, cy = getHeight() / 2f + ty;
        tx = fx + (cx - fx) * r - getWidth() / 2f;
        ty = fy + (cy - fy) * r - getHeight() / 2f;
        zoom = nz;
        clamp();
        invalidate();
    }

    private void animateZoomTo(float target, float fx, float fy) {
        stopAnim();
        final float start = zoom;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(220);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(a -> applyZoom(start + (target - start) * (float) a.getAnimatedValue(), fx, fy));
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) { notifyZoom(); }
        });
        anim.start();
    }

    private void stopAnim() { if (anim != null) { anim.cancel(); anim = null; } }
    private void notifyZoom() { if (listener != null) listener.onZoomChanged(zoom); }

    private float maxX() {
        if (bmp == null) return 0;
        return Math.max(0, (bmp.getWidth() * baseScale() * zoom - getWidth()) / 2f);
    }

    private void clamp() {
        if (bmp == null) return;
        float h = bmp.getHeight() * baseScale() * zoom;
        float mx = maxX(), my = Math.max(0, (h - getHeight()) / 2f);
        tx = Math.max(-mx, Math.min(mx, tx));
        ty = Math.max(-my, Math.min(my, ty));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        clamp();
        invalidate();
        if (Build.VERSION.SDK_INT >= 29) {
            // C1 / F3.13: keep Android's back gesture from stealing page swipes near the side edges.
            int band = (int) (48 * getResources().getDisplayMetrics().density);
            int tall = Math.min(h, (int) (200 * getResources().getDisplayMetrics().density));
            int top = (h - tall) / 2;
            List<Rect> rects = new ArrayList<>();
            rects.add(new Rect(0, top, band, top + tall));
            rects.add(new Rect(w - band, top, w, top + tall));
            setSystemGestureExclusionRects(rects);
        }
    }

    @Override protected void onDraw(Canvas c) {
        if (bmp == null) return;
        float s = baseScale() * zoom;
        float w = bmp.getWidth() * s, h = bmp.getHeight() * s;
        m.reset();
        m.postScale(s, s);
        m.postTranslate((getWidth() - w) / 2f + tx, (getHeight() - h) / 2f + ty);
        c.drawBitmap(bmp, m, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        scaleDet.onTouchEvent(e);
        gestDet.onTouchEvent(e);
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            if (!scaling) notifyZoom();
            postDelayed(() -> scaling = false, 80);
        }
        return true;
    }
}
