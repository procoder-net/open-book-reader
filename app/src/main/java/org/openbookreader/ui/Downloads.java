// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.ui;

import android.app.DownloadManager;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import org.openbookreader.core.Book;
import org.openbookreader.core.Ia;
import org.openbookreader.core.IaIds;
import org.openbookreader.core.Library;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** F2.4 / F2.7 / C2-6 / C2-13: offline download of an IA book's PDF into app storage, verified on completion. */
final class Downloads {
    private Downloads() { }

    static final long HEADROOM = 200L << 20;

    /** Returns null if started, or a bilingual reason it could not start. */
    static String start(Context c, Library lib, Book b, String remoteName, long size, boolean wifiOnly) {
        if (!IaIds.isValid(b.iaId) || remoteName == null) return Msg.CANT_READ;
        File dir = Services.booksDir(c);
        if (size > 0 && dir.getUsableSpace() < size + HEADROOM) return Msg.NO_SPACE;
        File dest;
        try { dest = IaIds.safeChild(dir, b.iaId + ".pdf"); } catch (IOException e) { return Msg.CANT_READ; }
        DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
        DownloadManager.Request r = new DownloadManager.Request(Uri.parse(Ia.downloadUrl(b.iaId, remoteName)))
                .setTitle(b.title)
                .setDescription("Open Book Reader")
                .setDestinationUri(Uri.fromFile(dest))
                .setAllowedOverMetered(!wifiOnly)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .addRequestHeader("User-Agent", "OpenBookReader (Android)");
        b.downloadId = dm.enqueue(r);
        b.downloadState = "downloading";
        b.localPath = dest.getAbsolutePath();
        b.pages = b.pages; // unchanged
        lib.update(b);
        getSharedSizes(c).edit().putLong(b.id, size).apply();
        return null;
    }

    private static android.content.SharedPreferences getSharedSizes(Context c) { return c.getSharedPreferences("dlsizes", Context.MODE_PRIVATE); }

    /** Poll DownloadManager for our stored id only (never trust a broadcast). Returns progress text or null. */
    static String refresh(Context c, Library lib, Book b) {
        if (b.downloadId < 0 || !("downloading".equals(b.downloadState) || "waitingForWifi".equals(b.downloadState))) return null;
        DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
        try (Cursor cur = dm.query(new DownloadManager.Query().setFilterById(b.downloadId))) {
            if (cur == null || !cur.moveToFirst()) { fail(lib, b); return Msg.DL_FAILED; }
            int status = cur.getInt(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            long done = cur.getLong(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
            long total = cur.getLong(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
            int reason = cur.getInt(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                long expected = getSharedSizes(c).getLong(b.id, 0);
                if (verify(new File(b.localPath), expected)) {
                    b.downloadState = "downloaded";
                    lib.update(b);
                    return null;
                }
                //noinspection ResultOfMethodCallIgnored
                new File(b.localPath).delete();
                fail(lib, b);
                return Msg.DL_FAILED;
            }
            if (status == DownloadManager.STATUS_FAILED) { fail(lib, b); return Msg.DL_FAILED; }
            if (status == DownloadManager.STATUS_PAUSED && reason == DownloadManager.PAUSED_QUEUED_FOR_WIFI) {
                if (!"waitingForWifi".equals(b.downloadState)) { b.downloadState = "waitingForWifi"; lib.update(b); }
                return Msg.two("وائی فائی کا انتظار", "Waiting for Wi-Fi");
            }
            int pct = total > 0 ? (int) (done * 100 / total) : 0;
            return Msg.two("ڈاؤن لوڈ " + pct + "%", "Downloading " + pct + "%");
        } catch (Exception e) {
            return null;
        }
    }

    static boolean verify(File f, long expectedSize) {
        if (!f.isFile() || f.length() < 5) return false;
        if (expectedSize > 0 && Math.abs(f.length() - expectedSize) > expectedSize / 100) return false;
        byte[] head = new byte[5];
        try (FileInputStream in = new FileInputStream(f)) {
            if (in.read(head) != 5) return false;
        } catch (IOException e) { return false; }
        return head[0] == '%' && head[1] == 'P' && head[2] == 'D' && head[3] == 'F' && head[4] == '-';
    }

    private static void fail(Library lib, Book b) {
        b.downloadState = "failed";
        b.downloadId = -1;
        b.localPath = null;
        lib.update(b);
    }

    static void cancelOrDelete(Context c, Library lib, Book b) {
        DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
        if (b.downloadId >= 0) dm.remove(b.downloadId);
        if (b.localPath != null) //noinspection ResultOfMethodCallIgnored
            new File(b.localPath).delete();
        b.downloadId = -1;
        b.localPath = null;
        b.downloadState = "none";
        lib.update(b);
    }
}
