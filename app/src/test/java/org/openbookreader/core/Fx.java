package org.openbookreader.core;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/** Test fixtures and fakes (local stand-ins, G9). */
final class Fx {
    static String read(String name) throws Exception {
        try (var in = Fx.class.getResourceAsStream("/fixtures/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
    static final class FakeClock implements RateLimiter.Clock {
        long now = 1_000_000;
        public long nowMs() { return now; }
    }
    static final class MapKv implements KeyValue {
        final Map<String, Object> m = new HashMap<>();
        public String getString(String k, String d) { Object v = m.get(k); return v == null ? d : (String) v; }
        public int getInt(String k, int d) { Object v = m.get(k); return v == null ? d : (Integer) v; }
        public void putString(String k, String v) { m.put(k, v); }
        public void putInt(String k, int v) { m.put(k, v); }
        public void remove(String k) { m.remove(k); }
        public Iterable<String> keys() { return m.keySet(); }
    }
    /** Scripted archive server: queue of responses, counts calls. */
    static final class FakeHttp implements Http {
        final Deque<Object> script = new ArrayDeque<>();
        final List<String> urls = new ArrayList<>();
        Http.Response fallback = new Http.Response(200, jpeg(), -1);
        public Http.Response get(String url) throws java.io.IOException {
            urls.add(url);
            Object o = script.poll();
            if (o == null) return fallback;
            if (o instanceof java.io.IOException) throw (java.io.IOException) o;
            return (Http.Response) o;
        }
    }
    static byte[] jpeg() { return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3, 4}; }
    static File tempDir() throws Exception { return Files.createTempDirectory("obr").toFile(); }
}
