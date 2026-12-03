package org.openbookreader.core;

import org.junit.Test;
import static org.junit.Assert.*;

/** E-F1, E-F4.1, E-F4.2-1..6, E-C9 undo, migration */
public class LibraryTest {
    Fx.FakeClock clock = new Fx.FakeClock();
    Fx.MapKv kv = new Fx.MapKv();
    Library lib = new Library(kv, clock);

    @Test public void addDedupes() {
        lib.add(Book.ia("x1", "T", "", "urd", true));
        lib.add(Book.ia("x1", "T again", "", "urd", true));
        assertEquals(1, lib.books().size());
    }
    @Test public void resumeLastPage() {
        Book b = lib.add(Book.ia("x1", "T", "", "urd", true));
        lib.setLastPage(b.id, 37);
        Library reopened = new Library(kv, clock);
        assertEquals(37, reopened.lastPage(b.id));
        assertEquals(b.id, reopened.lastBookId());
    }
    @Test public void namedBookmarkNewestFirstAndReplace() {
        lib.addBookmark("ia:x1", 10, "First"); clock.now++;
        lib.addBookmark("ia:x1", 37, "Surah Yasin");
        assertEquals("Surah Yasin", lib.bookmarks().get(0).label);
        lib.addBookmark("ia:x1", 37, "Yasin");
        assertEquals(2, lib.bookmarks().size());
        assertEquals("Yasin", lib.findBookmark("ia:x1", 37).label);
    }
    @Test public void labelCappedAt60() { assertEquals(60, lib.addBookmark("b", 1, "x".repeat(61)).label.length()); }
    @Test public void emptyLabelAllowed() { assertEquals("", lib.addBookmark("b", 1, "  ").label); }
    @Test public void removeBookmark() { lib.addBookmark("b", 37, "a"); lib.removeBookmark("b", 37); assertNull(lib.findBookmark("b", 37)); }
    @Test public void removeAndUndoRestoresEverything() {
        Book b = lib.add(Book.ia("x1", "T", "", "urd", true));
        lib.setLastPage(b.id, 12);
        for (int i = 0; i < 5; i++) lib.addBookmark(b.id, i, "m" + i);
        lib.addBookmark("other", 1, "keep");
        Library.Removed r = lib.remove(b.id);
        assertNull(lib.get(b.id)); assertEquals(1, lib.bookmarks().size()); assertNull(lib.lastBookId());
        lib.undoRemove(r);
        assertNotNull(lib.get(b.id)); assertEquals(6, lib.bookmarks().size()); assertEquals(12, lib.lastPage(b.id)); assertEquals(b.id, lib.lastBookId());
    }
    @Test public void twoThousandBookmarksFast() {
        for (int i = 0; i < 2000; i++) lib.addBookmark("b", i, "label " + i);
        long t = System.nanoTime();
        assertEquals(2000, lib.bookmarks().size());
        assertTrue((System.nanoTime() - t) / 1e6 < 500);
    }
    @Test public void perBookDirectionPersists() {
        Book b = lib.add(Book.ia("x1", "T", "", "eng", false));
        b.rtl = true; lib.update(b);
        assertTrue(new Library(kv, clock).get(b.id).rtl);
    }
    /** Found on a real phone: the reader saved its stale copy of the book after markOpened, wiping lastOpened. */
    @Test public void markOpenedReturnsFreshBookSoLaterSavesKeepIt() {
        lib.add(Book.ia("x1", "T", "", "urd", true));
        clock.now = 5_000;
        Book opened = lib.markOpened("ia:x1");
        assertNotNull(opened);
        assertEquals(5_000, opened.lastOpened);
        opened.pages = 30; lib.update(opened);          // what the reader does after opening
        assertEquals(5_000, lib.get("ia:x1").lastOpened);
        assertNull(lib.markOpened("missing"));
    }

}
