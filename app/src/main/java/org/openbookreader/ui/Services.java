// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.storage.StorageManager;

import org.openbookreader.core.*;

import java.io.File;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** App-wide singletons. One rate limiter for every archive.org request (X5). */
final class Services {
    private static Services instance;

    final Library library;
    final Http http;
    final RateLimiter limiter;
    final DiskCache pageCache;
    final PageFetcher fetcher;
    final ExecutorService net = Executors.newFixedThreadPool(2);
    final int bitmapBudgetBytes;
    volatile String lastError = "";
    final String version;

    static synchronized Services get(Context c) {
        if (instance == null) instance = new Services(c.getApplicationContext());
        return instance;
    }

    private Services(Context c) {
        RateLimiter.Clock clock = System::currentTimeMillis;
        library = new Library(new PrefsKv(c.getSharedPreferences("library", Context.MODE_PRIVATE)), clock);
        String v = "0";
        try { v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception ignored) { }
        version = v;
        http = new UrlHttp("OpenBookReader/" + v + " (Android; +https://github.com/procoder-net/open-book-reader)", 40L << 20);
        limiter = new RateLimiter(clock, new Random(), 1.0, 3);
        long max = 300L << 20;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                StorageManager sm = c.getSystemService(StorageManager.class);
                long quota = sm.getCacheQuotaBytes(sm.getUuidForPath(c.getCacheDir()));
                if (quota > 0) max = Math.min(max, quota); // C2-13
            } catch (Exception ignored) { }
        }
        pageCache = new DiskCache(new File(c.getCacheDir(), "pages"), max);
        fetcher = new PageFetcher(http, pageCache, limiter, Thread::sleep);
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        int memMb = am.getLargeMemoryClass();
        bitmapBudgetBytes = (int) Math.min(64L << 20, (memMb * (1L << 20)) / 4); // X9
    }

    static File booksDir(Context c) {
        File d = c.getExternalFilesDir("books");
        if (d == null) d = new File(c.getFilesDir(), "books");
        //noinspection ResultOfMethodCallIgnored
        d.mkdirs();
        return d;
    }
}
