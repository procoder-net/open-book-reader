// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import java.util.Random;

/**
 * X5: one shared token bucket for all archive.org requests (1/s sustained, burst 3),
 * Retry-After honoured (capped 300 s), full-jitter backoff, and a 10-minute circuit after 3 consecutive 403/429.
 */
public final class RateLimiter {
    public interface Clock { long nowMs(); }

    private final Clock clock;
    private final Random random;
    private final double ratePerMs;
    private final double burst;
    private double tokens;
    private long last;
    private long blockedUntil = 0;
    private int consecutiveRefusals = 0;
    private int failures = 0;

    public static final long CIRCUIT_MS = 10 * 60_000L;
    public static final long MAX_RETRY_AFTER_MS = 300_000L;

    public RateLimiter(Clock clock, Random random, double perSecond, int burst) {
        this.clock = clock; this.random = random;
        this.ratePerMs = perSecond / 1000.0; this.burst = burst; this.tokens = burst; this.last = clock.nowMs();
    }

    /** Milliseconds to wait before the next request may go out (0 = now). Reserves a token when 0. */
    public synchronized long acquireDelay() {
        long now = clock.nowMs();
        if (now < blockedUntil) return blockedUntil - now;
        tokens = Math.min(burst, tokens + (now - last) * ratePerMs);
        last = now;
        if (tokens >= 1) { tokens -= 1; return 0; }
        return (long) Math.ceil((1 - tokens) / ratePerMs);
    }

    public synchronized boolean circuitOpen() { return clock.nowMs() < blockedUntil && consecutiveRefusals >= 3; }

    public synchronized void onSuccess() { consecutiveRefusals = 0; failures = 0; }

    /** Record a refusal (403/429/503); returns how long to wait before retrying. */
    public synchronized long onRefused(int code, int retryAfterSec) {
        long now = clock.nowMs();
        if (code == 403 || code == 429) consecutiveRefusals++;
        failures++;
        long wait;
        if (consecutiveRefusals >= 3) wait = CIRCUIT_MS;
        else if (retryAfterSec >= 0) wait = Math.min(MAX_RETRY_AFTER_MS, retryAfterSec * 1000L);
        else {
            long cap = Math.min(30_000L, 2000L << Math.min(4, failures - 1)); // 2,4,8,16,30 s
            wait = (long) (random.nextDouble() * cap);                         // full jitter
            wait = Math.max(500, wait);
        }
        blockedUntil = Math.max(blockedUntil, now + wait);
        return wait;
    }
}
