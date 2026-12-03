// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import org.openbookreader.core.Book;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Small first-page covers for the library (cached in memory and in app storage). */
final class Covers {
    private static final LruCache<String, Bitmap> MEM = new LruCache<String, Bitmap>(6 << 20) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler UI_THREAD = new Handler(Looper.getMainLooper());

    private Covers() { }

    static void load(Context c, Book b, ImageView into) {
        String key = Integer.toHexString(b.id.hashCode());
        into.setTag(key);
        Bitmap m = MEM.get(key);
        if (m != null) { into.setImageBitmap(m); return; }
        into.setImageDrawable(null);
        Context app = c.getApplicationContext();
        EXEC.execute(() -> {
            File f = new File(new File(app.getFilesDir(), "covers"), key + ".jpg");
            Bitmap bmp = f.isFile() ? BitmapFactory.decodeFile(f.getPath()) : null;
            if (bmp == null) {
                try {
                    if (b.isIa()) bmp = IaPageSource.decode(Services.get(app).fetcher.fetch(b.iaId, 0, 200, 1), 200);
                    else {
                        PdfPageSource s = new PdfPageSource(app, b.isDownloaded() ? b.localPath : b.uri);
                        try { bmp = s.render(0, 200); } finally { s.close(); }
                    }
                    if (bmp != null) {
                        //noinspection ResultOfMethodCallIgnored
                        f.getParentFile().mkdirs();
                        try (FileOutputStream o = new FileOutputStream(f)) { bmp.compress(Bitmap.CompressFormat.JPEG, 85, o); }
                    }
                } catch (Throwable ignored) { }
            }
            final Bitmap out = bmp;
            if (out != null) UI_THREAD.post(() -> {
                MEM.put(key, out);
                if (key.equals(into.getTag())) into.setImageBitmap(out);
            });
        });
    }
}
