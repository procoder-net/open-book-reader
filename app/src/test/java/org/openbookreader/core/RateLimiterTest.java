package org.openbookreader.core;

import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;

/** E-X5-1..5 */
public class RateLimiterTest {
    @Test public void burstOfThreeThenOnePerSecond() {
        Fx.FakeClock c = new Fx.FakeClock();
        RateLimiter r = new RateLimiter(c, new Random(1), 1, 3);
        assertEquals(0, r.acquireDelay()); assertEquals(0, r.acquireDelay()); assertEquals(0, r.acquireDelay());
        long d = r.acquireDelay();
        assertTrue(d > 900 && d <= 1000);
        c.now += 1000;
        assertEquals(0, r.acquireDelay());
    }
    @Test public void retryAfterHonouredAndCapped() {
        Fx.FakeClock c = new Fx.FakeClock();
        RateLimiter r = new RateLimiter(c, new Random(1), 1, 3);
        assertEquals(20_000, r.onRefused(503, 20));
        assertEquals(300_000, r.onRefused(503, 9999));
    }
    @Test public void jitterWithinCap() {
        Fx.FakeClock c = new Fx.FakeClock();
        RateLimiter r = new RateLimiter(c, new Random(7), 1, 3);
        long w = r.onRefused(503, -1);
        assertTrue(w >= 500 && w <= 2000);
    }
    @Test public void circuitOpensAfterThreeRefusals() {
        Fx.FakeClock c = new Fx.FakeClock();
        RateLimiter r = new RateLimiter(c, new Random(1), 1, 3);
        r.onRefused(429, 1); r.onRefused(429, 1);
        assertFalse(r.circuitOpen());
        assertEquals(RateLimiter.CIRCUIT_MS, r.onRefused(403, -1));
        assertTrue(r.circuitOpen());
        c.now += RateLimiter.CIRCUIT_MS + 1;
        assertFalse(r.circuitOpen());
    }
    /** E-X5-5 abuse simulation: 10 minutes of held volume key / slider scrub = 1 attempt every 50 ms. */
    @Test public void abuseSessionStaysUnderSixtyPerMinute() {
        Fx.FakeClock c = new Fx.FakeClock();
        RateLimiter r = new RateLimiter(c, new Random(1), 1, 3);
        int sent = 0;
        for (int t = 0; t < 10 * 60 * 20; t++) { if (r.acquireDelay() == 0) sent++; c.now += 50; }
        assertTrue("sent " + sent, sent <= 10 * 60 + 3);
    }
}
