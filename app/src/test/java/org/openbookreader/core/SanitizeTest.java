package org.openbookreader.core;

import org.junit.Test;
import static org.junit.Assert.*;

/** E-X12-1..8 hostile metadata */
public class SanitizeTest {
    @Test public void stripsBidiOverride() { assertEquals("abc1 egap", Sanitize.title("abc\u202E1 egap")); }
    @Test public void stripsIsolatesAndMarks() { assertEquals("ab", Sanitize.title("a\u2066\u200Fb\u2069")); }
    @Test public void controlCharsBecomeSpace() { assertEquals("a b", Sanitize.title("a\u0000\u0007\nb")); }
    @Test public void capsLength() { assertEquals(200, Sanitize.title("x".repeat(10000)).length()); assertEquals(100, Sanitize.creator("y".repeat(500)).length()); }
    @Test public void nullSafe() { assertEquals("", Sanitize.title(null)); }
    @Test public void keepsUrdu() { assertEquals("جواہر القرآن", Sanitize.title("  جواہر   القرآن ")); }
    @Test public void htmlKeptAsText() { assertEquals("<b>x</b>", Sanitize.title("<b>x</b>")); }
    @Test public void collapsesWhitespace() { assertEquals("a b c", Sanitize.title("a \t b\r\n c")); }
}
