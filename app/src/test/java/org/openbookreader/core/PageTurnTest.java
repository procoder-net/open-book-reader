package org.openbookreader.core;

import org.junit.Test;
import static org.junit.Assert.*;
import static org.openbookreader.core.PageTurn.Result.*;

/** E-F3.4-1..6 (decision table + boundary) and E-F3.6 (zoomed edges). */
public class PageTurnTest {
    static final int W = 1080;
    @Test public void rtlFingerRightIsNext() { assertEquals(NEXT, PageTurn.decide(true, 300, 0, W, false, false, false)); }
    @Test public void rtlFingerLeftIsPrevious() { assertEquals(PREVIOUS, PageTurn.decide(true, -300, 0, W, false, false, false)); }
    @Test public void ltrFingerLeftIsNext() { assertEquals(NEXT, PageTurn.decide(false, -300, 0, W, false, false, false)); }
    @Test public void ltrFingerRightIsPrevious() { assertEquals(PREVIOUS, PageTurn.decide(false, 300, 0, W, false, false, false)); }
    @Test public void boundaryExactly12PercentDoesNotTurn() {
        float t = W * PageTurn.MIN_FRACTION;
        assertEquals(NONE, PageTurn.decide(true, t, 0, W, false, false, false));
        assertEquals(NEXT, PageTurn.decide(true, t + 1, 0, W, false, false, false));
    }
    @Test public void diagonalIsPan() { assertEquals(NONE, PageTurn.decide(true, 300, 260, W, false, false, false)); }
    @Test public void zoomedTurnsOnlyFromEdge() {
        assertEquals(NONE, PageTurn.decide(true, 300, 0, W, true, false, true));
        assertEquals(NEXT, PageTurn.decide(true, 300, 0, W, true, true, false));
        assertEquals(NONE, PageTurn.decide(false, -300, 0, W, true, true, false));
        assertEquals(NEXT, PageTurn.decide(false, -300, 0, W, true, false, true));
    }
    @Test public void nextArrowSideIsAbsolute() { assertTrue(PageTurn.nextIsLeft(true)); assertFalse(PageTurn.nextIsLeft(false)); }
    @Test public void zeroWidthSafe() { assertEquals(NONE, PageTurn.decide(true, 300, 0, 0, false, false, false)); }
}
