// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import java.io.IOException;

/** Minimal HTTP port so the network can be faked in tests (I0 / G9). */
public interface Http {
    final class Response {
        public final int code;
        public final byte[] body;
        /** Seconds from a Retry-After header, or -1. */
        public final int retryAfterSec;
        public Response(int code, byte[] body, int retryAfterSec) { this.code = code; this.body = body; this.retryAfterSec = retryAfterSec; }
    }
    Response get(String url) throws IOException;
}
