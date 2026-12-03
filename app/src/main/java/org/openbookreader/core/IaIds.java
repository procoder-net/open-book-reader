// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import java.io.File;
import java.io.IOException;
import java.util.regex.Pattern;

/** X10: Internet Archive identifiers and safe local file names. */
public final class IaIds {
    private IaIds() { }

    private static final Pattern ID = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._-]{0,99}$");

    public static boolean isValid(String id) {
        return id != null && ID.matcher(id).matches() && !id.contains("..");
    }

    /** Resolve name inside dir; throws if it would escape dir. */
    public static File safeChild(File dir, String name) throws IOException {
        if (name == null || name.isEmpty() || name.contains("/") || name.contains("\\") || name.contains("\0")
                || name.equals(".") || name.equals("..")) throw new IOException("bad name");
        File f = new File(dir, name);
        String base = dir.getCanonicalPath() + File.separator;
        if (!f.getCanonicalPath().startsWith(base)) throw new IOException("escapes dir");
        return f;
    }

    /** Percent-encode each path segment of a remote file name for a URL. */
    public static String encodePath(String remoteName) {
        StringBuilder b = new StringBuilder();
        String[] parts = remoteName.split("/", -1);
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].equals("..") || parts[i].equals(".")) throw new IllegalArgumentException("dot segment");
            if (i > 0) b.append('/');
            b.append(encodeSegment(parts[i]));
        }
        return b.toString();
    }

    static String encodeSegment(String s) {
        StringBuilder b = new StringBuilder();
        byte[] bytes = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        for (byte x : bytes) {
            int c = x & 0xFF;
            boolean unreserved = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '-' || c == '.' || c == '_' || c == '~';
            if (unreserved) b.append((char) c);
            else b.append('%').append(String.format("%02X", c));
        }
        return b.toString();
    }
}
