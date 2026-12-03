package org.openbookreader.core;

import org.junit.Test;
import java.io.IOException;
import java.util.Random;
import static org.junit.Assert.*;

/** E-F2.3-1..5, E-F2.6-1 */
public class PageFetcherTest {
    Fx.FakeClock clock = new Fx.FakeClock();
    Fx.FakeHttp http = new Fx.FakeHttp();
    long slept = 0;
    PageFetcher make() throws Exception {
        return new PageFetcher(http, new DiskCache(Fx.tempDir(), 50 << 20), new RateLimiter(clock, new Random(3), 1, 3),
                ms -> { slept += ms; clock.now += ms; });
    }
    @Test public void coldFetchOneRequestThenCacheHitZero() throws Exception {
        PageFetcher f = make();
        assertNotNull(f.fetch("bookA", 5, 1080, 3));
        assertEquals(1, http.urls.size());
        assertNotNull(f.fetch("bookA", 5, 1080, 3));
        assertEquals("cache hit makes no request", 1, http.urls.size());
    }
    @Test public void twoTooManyRequestsThenSuccess() throws Exception {
        PageFetcher f = make();
        http.script.add(new Http.Response(429, new byte[0], 2));
        http.script.add(new Http.Response(429, new byte[0], 4));
        assertNotNull(f.fetch("bookA", 1, 800, 4));
        assertEquals(3, http.urls.size());
        assertTrue("waited " + slept, slept >= 6000);
    }
    @Test public void missingPage() throws Exception {
        PageFetcher f = make();
        http.script.add(new Http.Response(404, new byte[0], -1));
        try { f.fetch("bookA", 7, 800, 3); fail(); } catch (PageFetcher.PageException e) { assertEquals(PageFetcher.PageException.Kind.MISSING, e.kind); }
    }
    @Test public void offlineAfterRetries() throws Exception {
        PageFetcher f = make();
        for (int i = 0; i < 3; i++) http.script.add(new IOException("no route"));
        try { f.fetch("bookA", 1, 800, 3); fail(); } catch (PageFetcher.PageException e) { assertEquals(PageFetcher.PageException.Kind.OFFLINE, e.kind); }
    }
    @Test public void htmlInsteadOfImageRejectedAndNotCached() throws Exception {
        PageFetcher f = make();
        http.script.add(new Http.Response(200, "<html>captive portal</html>".getBytes(), -1));
        try { f.fetch("bookA", 1, 800, 1); fail(); } catch (PageFetcher.PageException e) { assertEquals(PageFetcher.PageException.Kind.BAD_DATA, e.kind); }
        assertNull(f.cached("bookA", 1, 800));
    }
    @Test public void blockedLegalStatus() throws Exception {
        PageFetcher f = make();
        http.script.add(new Http.Response(451, new byte[0], -1));
        try { f.fetch("bookA", 1, 800, 3); fail(); } catch (PageFetcher.PageException e) { assertEquals(PageFetcher.PageException.Kind.BLOCKED, e.kind); }
    }
    @Test public void invalidIdNeverRequested() throws Exception {
        PageFetcher f = make();
        try { f.fetch("../etc", 1, 800, 3); fail(); } catch (PageFetcher.PageException e) { assertEquals(0, http.urls.size()); }
    }
}
