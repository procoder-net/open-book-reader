// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Comparator;

/** F2.5: size-capped file cache, least-recently-used evicted first. Keys are sanitised (X10). */
public final class DiskCache {
    private final File dir;
    private long maxBytes;

    public DiskCache(File dir, long maxBytes) {
        this.dir = dir; this.maxBytes = maxBytes;
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
    }

    public void setMaxBytes(long b) { maxBytes = b; trim(); }

    static String fileName(String key) {
        StringBuilder b = new StringBuilder();
        for (char c : key.toCharArray()) b.append(Character.isLetterOrDigit(c) || c == '.' || c == '-' || c == '_' ? c : '~');
        String s = b.toString();
        if (s.length() > 150) s = s.substring(0, 120) + "~" + Integer.toHexString(key.hashCode());
        return s.replace("..", "~~");
    }

    public synchronized byte[] get(String key) {
        File f = new File(dir, fileName(key));
        if (!f.isFile()) return null;
        try {
            byte[] b = Files.readAllBytes(f.toPath());
            //noinspection ResultOfMethodCallIgnored
            f.setLastModified(System.currentTimeMillis());
            return b;
        } catch (IOException e) { return null; }
    }

    public synchronized void put(String key, byte[] data) {
        File f = new File(dir, fileName(key));
        File tmp = new File(dir, fileName(key) + ".tmp");
        try (FileOutputStream o = new FileOutputStream(tmp)) {
            o.write(data);
        } catch (IOException e) { return; }
        //noinspection ResultOfMethodCallIgnored
        tmp.renameTo(f);
        trim();
    }

    public synchronized void remove(String key) {
        //noinspection ResultOfMethodCallIgnored
        new File(dir, fileName(key)).delete();
    }

    /** L1: purge every cached page of one book. */
    public synchronized int removePrefix(String prefix) {
        String p = fileName(prefix);
        File[] fs = dir.listFiles();
        int n = 0;
        if (fs != null) for (File f : fs) if (f.getName().startsWith(p) && f.delete()) n++;
        return n;
    }

    public synchronized long size() {
        File[] fs = dir.listFiles();
        long t = 0;
        if (fs != null) for (File f : fs) t += f.length();
        return t;
    }

    synchronized void trim() {
        File[] fs = dir.listFiles();
        if (fs == null) return;
        long total = 0;
        for (File f : fs) total += f.length();
        if (total <= maxBytes) return;
        Arrays.sort(fs, Comparator.comparingLong(File::lastModified));
        for (File f : fs) {
            if (total <= maxBytes) break;
            long len = f.length();
            if (f.delete()) total -= len;
        }
    }
}
