package org.openbookreader.core;

import org.junit.Test;
import java.io.File;
import static org.junit.Assert.*;

/** E-F2.5-1..3 */
public class DiskCacheTest {
    @Test public void putGetAndCapEvictsOldest() throws Exception {
        File d = Fx.tempDir();
        DiskCache c = new DiskCache(d, 3000);
        for (int i = 0; i < 5; i++) { c.put("k" + i, new byte[1000]); new File(d, "k" + i).setLastModified(1000L * i); }
        c.trim();
        assertTrue(c.size() <= 3000);
        assertNull(c.get("k0"));
        assertNotNull(c.get("k4"));
    }
    @Test public void removePrefixPurgesOneBook() throws Exception {
        DiskCache c = new DiskCache(Fx.tempDir(), 1 << 20);
        c.put("bookA_1_600", new byte[3]); c.put("bookA_2_600", new byte[3]); c.put("bookB_1_600", new byte[3]);
        assertEquals(2, c.removePrefix("bookA_"));
        assertNotNull(c.get("bookB_1_600"));
    }
    @Test public void hostileKeysStayInside() throws Exception {
        File d = Fx.tempDir();
        DiskCache c = new DiskCache(d, 1 << 20);
        c.put("../../evil", new byte[]{1});
        assertFalse(new File(d.getParentFile().getParentFile(), "evil").exists());
        assertNotNull(c.get("../../evil"));
    }
}
