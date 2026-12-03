// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** F1, F4: the library, reading progress and bookmarks. System of record = the app. */
public final class Library {
    public static final int SCHEMA = 1;
    public static final int MAX_LABEL = 60;

    public static final class Bookmark {
        public final String bookId, label;
        public final int page;
        public final long time;
        public Bookmark(String bookId, int page, String label, long time) {
            this.bookId = bookId; this.page = page; this.label = label; this.time = time;
        }
    }

    /** Everything removed with a book, for Undo (C9). */
    public static final class Removed {
        final Book book; final int lastPage; final List<Bookmark> marks; final boolean wasLast;
        Removed(Book b, int p, List<Bookmark> m, boolean wasLast) { book = b; lastPage = p; marks = m; this.wasLast = wasLast; }
        public String title() { return book.title; }
    }

    private final KeyValue kv;
    private final RateLimiter.Clock clock;

    public Library(KeyValue kv, RateLimiter.Clock clock) { this.kv = kv; this.clock = clock; }

    // ---------------- books
    public List<Book> books() {
        List<Book> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(kv.getString("books", "[]"));
            for (int i = 0; i < a.length(); i++) out.add(Book.fromJson(a.getJSONObject(i)));
        } catch (Exception ignored) { }
        return out;
    }

    /** Books sorted newest-opened first (then newest added). */
    public List<Book> booksByRecent() {
        List<Book> l = books();
        l.sort(Comparator.<Book>comparingLong(b -> Math.max(b.lastOpened, b.added)).reversed());
        return l;
    }

    void save(List<Book> books) {
        JSONArray a = new JSONArray();
        try { for (Book b : books) a.put(b.toJson()); } catch (org.json.JSONException e) { return; }
        kv.putString("books", a.toString());
        kv.putInt("schema", SCHEMA);
    }

    public Book get(String id) {
        for (Book b : books()) if (b.id.equals(id)) return b;
        return null;
    }

    /** Add or keep (dedupe by id). Returns the stored book. */
    public Book add(Book b) {
        List<Book> l = books();
        for (Book x : l) if (x.id.equals(b.id)) return x;
        b.added = clock.nowMs();
        l.add(b);
        save(l);
        return b;
    }

    public void update(Book b) {
        List<Book> l = books();
        for (int i = 0; i < l.size(); i++) if (l.get(i).id.equals(b.id)) { l.set(i, b); save(l); return; }
    }

    public Removed remove(String id) {
        List<Book> l = books();
        Book gone = null;
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).id.equals(id)) gone = l.remove(i);
        if (gone == null) return null;
        save(l);
        int lp = lastPage(id);
        List<Bookmark> marks = new ArrayList<>();
        List<Bookmark> keep = new ArrayList<>();
        for (Bookmark m : bookmarks()) (m.bookId.equals(id) ? marks : keep).add(m);
        saveBookmarks(keep);
        kv.remove("last:" + id);
        boolean wasLast = id.equals(kv.getString("lastBook", null));
        if (wasLast) kv.remove("lastBook");
        return new Removed(gone, lp, marks, wasLast);
    }

    public void undoRemove(Removed r) {
        if (r == null) return;
        List<Book> l = books();
        l.add(r.book);
        save(l);
        if (r.lastPage > 0) kv.putInt("last:" + r.book.id, r.lastPage);
        List<Bookmark> all = bookmarks();
        all.addAll(r.marks);
        all.sort(Comparator.comparingLong((Bookmark m) -> m.time).reversed());
        saveBookmarks(all);
        if (r.wasLast) kv.putString("lastBook", r.book.id);
    }

    // ---------------- progress
    public int lastPage(String id) { return kv.getInt("last:" + id, 0); }

    public void setLastPage(String id, int page) {
        kv.putInt("last:" + id, page);
        kv.putString("lastBook", id);
    }

    public String lastBookId() {
        String id = kv.getString("lastBook", null);
        return id != null && get(id) != null ? id : null;
    }

    /** Stamps lastOpened and returns the stored book; callers must keep using this copy, or a later
     *  update() with an older copy would undo the stamp. Null if the book is not in the library. */
    public Book markOpened(String id) {
        Book b = get(id);
        if (b == null) return null;
        b.lastOpened = clock.nowMs();
        update(b);
        return b;
    }

    // ---------------- bookmarks
    public List<Bookmark> bookmarks() {
        List<Bookmark> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(kv.getString("bookmarks", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Bookmark(o.getString("book"), o.getInt("page"), o.optString("label", ""), o.optLong("time")));
            }
        } catch (Exception ignored) { }
        return out;
    }

    void saveBookmarks(List<Bookmark> l) {
        JSONArray a = new JSONArray();
        try {
            for (Bookmark m : l) {
                JSONObject o = new JSONObject();
                o.put("book", m.bookId); o.put("page", m.page); o.put("label", m.label); o.put("time", m.time);
                a.put(o);
            }
        } catch (org.json.JSONException e) { return; }
        kv.putString("bookmarks", a.toString());
    }

    public Bookmark findBookmark(String bookId, int page) {
        for (Bookmark m : bookmarks()) if (m.bookId.equals(bookId) && m.page == page) return m;
        return null;
    }

    /** F4.2: newest first; replaces a bookmark on the same page; label trimmed to 60 chars. */
    public Bookmark addBookmark(String bookId, int page, String label) {
        String l = Sanitize.text(label == null ? "" : label, MAX_LABEL);
        List<Bookmark> all = bookmarks();
        all.removeIf(m -> m.bookId.equals(bookId) && m.page == page);
        Bookmark b = new Bookmark(bookId, page, l, clock.nowMs());
        all.add(0, b);
        saveBookmarks(all);
        return b;
    }

    public void removeBookmark(String bookId, int page) {
        List<Bookmark> all = bookmarks();
        all.removeIf(m -> m.bookId.equals(bookId) && m.page == page);
        saveBookmarks(all);
    }


}
