package org.openbookreader.core;

import org.junit.Test;
import static org.junit.Assert.*;

/** E-F5.2-1..9 */
public class DirectionTest {
    @Test public void urduCodeIsRtl() { assertTrue(Direction.defaultRtl("urd", null)); }
    @Test public void urduNameIsRtl() { assertTrue(Direction.defaultRtl("Urdu", "")); }
    @Test public void arabicPersianPashtoHebrewRtl() {
        for (String l : new String[]{"ara", "Arabic", "fas", "per", "Persian", "pus", "heb", "snd", "ur-PK"}) assertTrue(l, Direction.defaultRtl(l, null));
    }
    @Test public void englishHindiLtr() { assertFalse(Direction.defaultRtl("eng", null)); assertFalse(Direction.defaultRtl("hin", "lr")); }
    @Test public void progressionRlMakesRtl() { assertTrue(Direction.defaultRtl("eng", "rl")); assertTrue(Direction.defaultRtl(null, "RL")); }
    @Test public void languageBeatsWrongProgression() { assertTrue(Direction.defaultRtl("urd", "lr")); }
    @Test public void multiLanguageWithUrdu() { assertTrue(Direction.defaultRtl("eng;urd", null)); }
    @Test public void unknownDefaultsRtl() { assertTrue(Direction.defaultRtl(null, null)); assertTrue(Direction.defaultRtl("", "lr")); assertTrue(Direction.defaultRtl(" ; ", null)); }
    @Test public void namedLtrLanguageIsLtr() { assertFalse(Direction.defaultRtl("Indonesian", null)); assertFalse(Direction.defaultRtl("English", "lr")); }
    @Test public void fileNameGuess() {
        assertTrue(Direction.guessRtlFromFileName("old_book_volume_1.pdf"));
        assertTrue(Direction.guessRtlFromFileName("کتاب.pdf"));
        assertTrue("local PDFs default RTL", Direction.guessRtlFromFileName("alice.pdf"));
    }
}
