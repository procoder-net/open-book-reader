// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import org.json.JSONObject;

/** Canonical book record shared by every source (I0). */
public final class Book {
    public static final String PDF = "pdf", IA = "ia";

    public String id;          // "pdf:<uri>" or "ia:<identifier>"
    public String kind;
    public String title = "", creator = "", language = "";
    public boolean rtl;
    public int pages;          // 0 = unknown
    public String uri;         // local PDF content uri
    public String iaId;        // archive identifier
    public String localPath;   // downloaded PDF path (app storage)
    public long downloadId = -1;
    public String downloadState = "none"; // none | downloading | waitingForWifi | downloaded | failed
    public int openFailures;
    public long lastOpened, added, lastChecked;
    public String blocked;     // L1 reason, null = readable

    public static Book pdf(String uri, String fileName) {
        Book b = new Book();
        b.id = "pdf:" + uri; b.kind = PDF; b.uri = uri; b.title = Sanitize.title(prettyName(fileName));
        b.rtl = Direction.guessRtlFromFileName(fileName);
        return b;
    }

    public static Book ia(String iaId, String title, String creator, String language, boolean rtl) {
        Book b = new Book();
        b.id = "ia:" + iaId; b.kind = IA; b.iaId = iaId;
        b.title = Sanitize.title(title); b.creator = Sanitize.creator(creator); b.language = language; b.rtl = rtl;
        return b;
    }

    /** "my_old_book_vol_2.pdf" -> "my old book vol 2". */
    static String prettyName(String f) {
        if (f == null) return "Book";
        String t = f.replaceAll("(?i)\\.pdf$", "").replace('_', ' ').trim();
        return t.isEmpty() ? f : t;
    }

    public boolean isIa() { return IA.equals(kind); }
    public boolean isDownloaded() { return "downloaded".equals(downloadState) && localPath != null; }

    JSONObject toJson() throws org.json.JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id); o.put("kind", kind); o.put("title", title); o.put("creator", creator);
        o.put("language", language); o.put("rtl", rtl); o.put("pages", pages);
        if (uri != null) o.put("uri", uri);
        if (iaId != null) o.put("iaId", iaId);
        if (localPath != null) o.put("localPath", localPath);
        o.put("downloadId", downloadId); o.put("downloadState", downloadState);
        o.put("openFailures", openFailures); o.put("lastOpened", lastOpened); o.put("added", added);
        o.put("lastChecked", lastChecked);
        if (blocked != null) o.put("blocked", blocked);
        return o;
    }

    static Book fromJson(JSONObject o) throws org.json.JSONException {
        Book b = new Book();
        b.id = o.getString("id"); b.kind = o.optString("kind", PDF);
        b.title = o.optString("title", ""); b.creator = o.optString("creator", "");
        b.language = o.optString("language", ""); b.rtl = o.optBoolean("rtl", false);
        b.pages = o.optInt("pages", 0);
        b.uri = o.has("uri") ? o.getString("uri") : null;
        b.iaId = o.has("iaId") ? o.getString("iaId") : null;
        b.localPath = o.has("localPath") ? o.getString("localPath") : null;
        b.downloadId = o.optLong("downloadId", -1); b.downloadState = o.optString("downloadState", "none");
        b.openFailures = o.optInt("openFailures", 0); b.lastOpened = o.optLong("lastOpened", 0);
        b.added = o.optLong("added", 0); b.lastChecked = o.optLong("lastChecked", 0);
        b.blocked = o.has("blocked") ? o.getString("blocked") : null;
        return b;
    }
}
