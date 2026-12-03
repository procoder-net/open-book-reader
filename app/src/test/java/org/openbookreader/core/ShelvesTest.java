package org.openbookreader.core;

import org.junit.Test;
import java.nio.file.*;
import static org.junit.Assert.*;

/** E-F6.8-1: shipped shelves asset parses and every shelf builds a valid query. */
public class ShelvesTest {
    @Test public void assetParses() throws Exception {
        String json = new String(Files.readAllBytes(Paths.get("src/main/assets/shelves.json")), "UTF-8");
        var shelves = Shelves.parse(json);
        assertTrue(shelves.size() >= 3);
        for (var s : shelves) assertTrue(Ia.searchUrl(s.query, s.lang, 1).startsWith("https://archive.org/"));
    }
}
