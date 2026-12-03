// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import java.io.IOException;

/** F2.3: get one IA page image: disk cache first, then a polite network request. */
public final class PageFetcher {
    public interface Sleeper { void sleep(long ms) throws InterruptedException; }

    public static final class PageException extends IOException {
        public final Kind kind;
        public enum Kind { OFFLINE, MISSING, BUSY, BLOCKED, BAD_DATA }
        public PageException(Kind k, String msg) { super(msg); kind = k; }
    }

    private final Http http;
    private final DiskCache cache;
    private final RateLimiter limiter;
    private final Sleeper sleeper;
    private volatile int requests = 0;

    public PageFetcher(Http http, DiskCache cache, RateLimiter limiter, Sleeper sleeper) {
        this.http = http; this.cache = cache; this.limiter = limiter; this.sleeper = sleeper;
    }

    public int requestCount() { return requests; }

    public static String key(String id, int index, int width) { return id + "_" + index + "_" + Ia.widthBucket(width); }

    public byte[] cached(String id, int index, int width) { return cache.get(key(id, index, width)); }

    /** Fetch page bytes. maxAttempts bounds retries for this call (the reader may ask again later). */
    public byte[] fetch(String id, int index, int width, int maxAttempts) throws PageException, InterruptedException {
        if (!IaIds.isValid(id)) throw new PageException(PageException.Kind.BAD_DATA, "bad id");
        byte[] hit = cache.get(key(id, index, width));
        if (hit != null) return hit;
        String url = Ia.pageUrl(id, index, width);
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            if (limiter.circuitOpen()) throw new PageException(PageException.Kind.BUSY, "circuit open");
            long d;
            while ((d = limiter.acquireDelay()) > 0) {
                if (d > 60_000) throw new PageException(PageException.Kind.BUSY, "wait " + d);
                sleeper.sleep(d);
            }
            Http.Response r;
            try {
                requests++;
                r = http.get(url);
            } catch (IOException e) {
                if (attempt == maxAttempts) throw new PageException(PageException.Kind.OFFLINE, e.getMessage());
                sleeper.sleep(1000L * attempt);
                continue;
            }
            if (r.code == 200 && r.body.length > 0) {
                if (!looksLikeImage(r.body)) throw new PageException(PageException.Kind.BAD_DATA, "not an image");
                limiter.onSuccess();
                cache.put(key(id, index, width), r.body);
                return r.body;
            }
            if (r.code == 404) throw new PageException(PageException.Kind.MISSING, "404");
            if (r.code == 451 || r.code == 401) throw new PageException(PageException.Kind.BLOCKED, String.valueOf(r.code));
            if (r.code == 403 || r.code == 429 || r.code == 503 || r.code >= 500) {
                long wait = limiter.onRefused(r.code, r.retryAfterSec);
                if (attempt == maxAttempts || wait > 60_000) throw new PageException(PageException.Kind.BUSY, String.valueOf(r.code));
                continue; // acquireDelay() now waits out the backoff
            }
            throw new PageException(PageException.Kind.BAD_DATA, "HTTP " + r.code);
        }
        throw new PageException(PageException.Kind.BUSY, "gave up");
    }

    /** JPEG, PNG or WebP magic numbers. */
    static boolean looksLikeImage(byte[] b) {
        if (b.length < 4) return false;
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8) return true;
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return true;
        return b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E';
    }
}
