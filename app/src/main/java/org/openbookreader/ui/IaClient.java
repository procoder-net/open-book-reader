// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import org.openbookreader.core.Http;
import org.openbookreader.core.RateLimiter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** JSON GETs to archive.org through the shared rate limiter (X5). Call off the main thread. */
final class IaClient {
    private IaClient() { }

    static String getJson(Services s, String url) throws IOException, InterruptedException {
        RateLimiter lim = s.limiter;
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (lim.circuitOpen()) throw new IOException("busy");
            long d;
            while ((d = lim.acquireDelay()) > 0) { if (d > 60_000) throw new IOException("busy"); Thread.sleep(d); }
            Http.Response r;
            try { r = s.http.get(url); } catch (IOException e) { s.lastError = e.getMessage(); if (attempt == 3) throw e; Thread.sleep(1000L * attempt); continue; }
            if (r.code == 200) { lim.onSuccess(); return new String(r.body, StandardCharsets.UTF_8); }
            s.lastError = "HTTP " + r.code + " " + url;
            if (r.code == 403 || r.code == 429 || r.code >= 500) { lim.onRefused(r.code, r.retryAfterSec); continue; }
            throw new IOException("HTTP " + r.code);
        }
        throw new IOException("busy");
    }
}
