// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.openbookreader.core.PageFetcher;

import java.io.IOException;

/** Streams Internet Archive page images (F2.3), bounds-checked before decoding (X9). */
final class IaPageSource implements PageSource {
    static final long MAX_PIXELS = 12_000_000L;
    private final PageFetcher fetcher;
    private final String id;
    private final int count;

    IaPageSource(PageFetcher fetcher, String id, int count) { this.fetcher = fetcher; this.id = id; this.count = count; }

    @Override public int count() { return count; }

    @Override public Bitmap render(int index, int widthPx) throws IOException, InterruptedException {
        byte[] data = fetcher.fetch(id, index, widthPx, 4);
        return decode(data, widthPx);
    }

    /** Cached bytes only (no network), or null. */
    Bitmap renderCached(int index, int widthPx) {
        byte[] d = fetcher.cached(id, index, widthPx);
        try { return d == null ? null : decode(d, widthPx); } catch (IOException e) { return null; }
    }

    static Bitmap decode(byte[] data, int targetWidth) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException("not an image");
        if ((long) o.outWidth * o.outHeight > MAX_PIXELS * 4) throw new IOException("image too large");
        int sample = 1;
        while (o.outWidth / (sample * 2) >= targetWidth
                || (long) (o.outWidth / sample) * (o.outHeight / sample) > MAX_PIXELS
                || Math.max(o.outWidth, o.outHeight) / sample > MAX_EDGE) sample *= 2;
        BitmapFactory.Options d = new BitmapFactory.Options();
        d.inSampleSize = sample;
        d.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap b = BitmapFactory.decodeByteArray(data, 0, data.length, d);
        if (b == null) throw new IOException("decode failed");
        return b;
    }

    @Override public boolean isRemote() { return true; }
    @Override public void close() { }
}
