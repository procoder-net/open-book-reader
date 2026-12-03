// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Real HTTP over HttpURLConnection: HTTPS + archive.org hosts only (X2), polite User-Agent (X5). */
public final class UrlHttp implements Http {
    private final String userAgent;
    private final long maxBytes;

    public UrlHttp(String userAgent, long maxBytes) { this.userAgent = userAgent; this.maxBytes = maxBytes; }

    static boolean allowedHost(URL u) {
        String h = u.getHost();
        return "https".equals(u.getProtocol()) && (h.equals("archive.org") || h.endsWith(".archive.org"));
    }

    @Override public Response get(String url) throws IOException {
        URL u = new URL(url);
        for (int hops = 0; hops < 5; hops++) {
            if (!allowedHost(u)) throw new IOException("Blocked host: " + u.getHost());
            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", userAgent);
            int code = c.getResponseCode();
            if (code >= 300 && code < 400 && c.getHeaderField("Location") != null) {
                u = new URL(u, c.getHeaderField("Location"));
                c.disconnect();
                continue;
            }
            int retry = -1;
            String ra = c.getHeaderField("Retry-After");
            if (ra != null) try { retry = Integer.parseInt(ra.trim()); } catch (NumberFormatException ignored) { }
            byte[] body;
            try (InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream()) {
                body = in == null ? new byte[0] : readAll(in, maxBytes);
            } finally { c.disconnect(); }
            return new Response(code, body, retry);
        }
        throw new IOException("Too many redirects");
    }

    static byte[] readAll(InputStream in, long max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > max) throw new IOException("Response too large");
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }
}
