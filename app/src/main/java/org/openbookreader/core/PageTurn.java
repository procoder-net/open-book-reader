// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

/** F3.4 / F3.6: what a horizontal fling means for a book. Absolute screen directions only (C4). */
public final class PageTurn {
    private PageTurn() { }

    public enum Result { NEXT, PREVIOUS, NONE }

    /** Minimum horizontal travel as a fraction of view width (strictly greater than this turns). */
    public static final float MIN_FRACTION = 0.12f;

    /**
     * @param rtl         book reads right-to-left
     * @param dx          finger movement in px (positive = moved to the right)
     * @param dy          vertical movement in px
     * @param viewWidth   width of the page view in px
     * @param zoomed      page is zoomed in
     * @param atLeftEdge  (zoomed only) gesture started with the page's left edge visible
     * @param atRightEdge (zoomed only) gesture started with the page's right edge visible
     */
    public static Result decide(boolean rtl, float dx, float dy, int viewWidth,
                                boolean zoomed, boolean atLeftEdge, boolean atRightEdge) {
        if (viewWidth <= 0) return Result.NONE;
        if (Math.abs(dx) <= Math.abs(dy) * 1.3f) return Result.NONE;
        if (Math.abs(dx) <= viewWidth * MIN_FRACTION) return Result.NONE;
        boolean fingerRight = dx > 0;
        if (zoomed) {
            if (fingerRight && !atLeftEdge) return Result.NONE;
            if (!fingerRight && !atRightEdge) return Result.NONE;
        }
        // RTL book: finger to the right shows the next page (like turning an Urdu book).
        boolean next = rtl == fingerRight;
        return next ? Result.NEXT : Result.PREVIOUS;
    }

    /** Which screen-side arrow is "next": true = left button is next. */
    public static boolean nextIsLeft(boolean rtl) { return rtl; }
}
