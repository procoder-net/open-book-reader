package org.openbookreader.core;

import org.junit.Test;
import static org.junit.Assert.*;

/** E-F3.8-1..4 (C5b) */
public class DigitsTest {
    @Test public void western() { assertEquals(50, Digits.parsePage("50", 490)); }
    @Test public void urduDigits() { assertEquals(50, Digits.parsePage("۵۰", 490)); }
    @Test public void arabicIndicDigits() { assertEquals(250, Digits.parsePage("٢٥٠", 490)); }
    @Test public void outOfRange() { assertEquals(-1, Digits.parsePage("491", 490)); assertEquals(-1, Digits.parsePage("0", 490)); }
    @Test public void junk() { assertEquals(-1, Digits.parsePage("5a", 490)); assertEquals(-1, Digits.parsePage("", 490)); assertEquals(-1, Digits.parsePage("99999999999", 490)); }
    @Test public void spacesIgnored() { assertEquals(12, Digits.parsePage(" 1 2 ", 490)); }
}
