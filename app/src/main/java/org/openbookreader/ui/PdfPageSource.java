// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.IOException;

/** Local or downloaded PDF via Android's PdfRenderer. Hostile files fail with a message, not a crash (X8). */
final class PdfPageSource implements PageSource {
    static final class LockedException extends IOException { LockedException() { super("locked"); } }
    static final class DamagedException extends IOException { DamagedException(String m) { super(m); } }

    private final ParcelFileDescriptor fd;
    private final PdfRenderer renderer;

    PdfPageSource(Context c, String uriOrPath) throws IOException {
        ParcelFileDescriptor f;
        if (uriOrPath.startsWith("/")) f = ParcelFileDescriptor.open(new File(uriOrPath), ParcelFileDescriptor.MODE_READ_ONLY);
        else f = c.getContentResolver().openFileDescriptor(Uri.parse(uriOrPath), "r");
        if (f == null) throw new IOException("cannot open");
        fd = f;
        try {
            renderer = new PdfRenderer(fd);
        } catch (SecurityException e) {
            close();
            throw new LockedException();
        } catch (IOException | RuntimeException e) {
            try { fd.close(); } catch (Exception ignored) { }
            throw new DamagedException("corrupt: " + e.getMessage());
        }
        if (renderer.getPageCount() <= 0) { close(); throw new DamagedException("empty"); }
    }

    @Override public synchronized int count() { return renderer.getPageCount(); }

    @Override public synchronized Bitmap render(int index, int widthPx) throws IOException {
        PdfRenderer.Page page = renderer.openPage(index);
        try {
            float pw = Math.max(1, page.getWidth()), ph = Math.max(1, page.getHeight());
            int w = Math.max(64, widthPx);
            int h = Math.round(w * ph / pw);
            float shrink = Math.max(1f, Math.max(w, h) / (float) MAX_EDGE); // X8c: cap whatever the declared size
            w = Math.max(64, Math.round(w / shrink));
            h = Math.max(64, Math.round(h / shrink));
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            bmp.eraseColor(Color.WHITE);
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            return bmp;
        } catch (RuntimeException e) {
            throw new IOException("render failed: " + e.getMessage());
        } finally {
            page.close();
        }
    }

    @Override public boolean isRemote() { return false; }

    @Override public synchronized void close() {
        try { if (renderer != null) renderer.close(); } catch (Exception ignored) { }
        try { fd.close(); } catch (Exception ignored) { }
    }
}
