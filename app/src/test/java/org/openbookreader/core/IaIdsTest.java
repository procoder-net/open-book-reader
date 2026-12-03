package org.openbookreader.core;

import org.junit.Test;
import java.io.File;
import java.io.IOException;
import static org.junit.Assert.*;

/** E-X10-1..30: hostile identifiers and file names never escape the directory. */
public class IaIdsTest {
    @Test public void validIds() {
        for (String s : new String[]{"in.ernet.dli.2015.374732", "alice_1865", "OldBook-Vol1", "a"}) assertTrue(s, IaIds.isValid(s));
    }
    @Test public void hostileIdsRejected() {
        String[] bad = {"../x", "..", ".", "a/b", "a\\b", "", " ", "-start", ".hidden", "a..b", "a b", "a%2e%2e",
                "x".repeat(101), "a\0b", "a?b", "a#b", "a:b", "C:\\x", "/etc/passwd", "%00", "a\nb", "ä", "a*b", "a|b", "a\"b", "a<b"};
        for (String s : bad) assertFalse("should reject: " + s, IaIds.isValid(s));
    }
    @Test public void safeChildBlocksEscapes() throws Exception {
        File dir = Fx.tempDir();
        for (String s : new String[]{"../x", "a/../../b", "..", ".", "a/b", "", "x\0y"}) {
            try { IaIds.safeChild(dir, s); fail("escaped: " + s); } catch (IOException expected) { }
        }
        assertTrue(IaIds.safeChild(dir, "book.pdf").getPath().startsWith(dir.getPath()));
    }
    @Test public void encodePathEncodesAndRejectsDots() {
        assertEquals("sub/My%20Book%23.pdf", IaIds.encodePath("sub/My Book#.pdf"));
        assertEquals("%D8%A7.pdf", IaIds.encodePath("ا.pdf"));
        try { IaIds.encodePath("a/../b.pdf"); fail(); } catch (IllegalArgumentException expected) { }
    }
}
