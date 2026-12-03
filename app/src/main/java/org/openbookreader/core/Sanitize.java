// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

/** X12: clean untrusted metadata text before showing or storing it. */
public final class Sanitize {
    private Sanitize() { }

    public static String text(String s, int max) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(Math.min(s.length(), max + 8));
        boolean space = false;
        for (int i = 0; i < s.length() && b.length() < max; i++) {
            char c = s.charAt(i);
            boolean control = c < 0x20 || (c >= 0x7F && c <= 0x9F);
            boolean bidi = (c >= '‪' && c <= '‮') || (c >= '⁦' && c <= '⁩')
                    || c == '‎' || c == '‏' || c == '؜';
            if (bidi) continue;
            if (control || Character.isWhitespace(c)) {
                if (!space && b.length() > 0) { b.append(' '); space = true; }
                continue;
            }
            b.append(c);
            space = false;
        }
        return b.toString().trim();
    }

    public static String title(String s) { return text(s, 200); }
    public static String creator(String s) { return text(s, 100); }
}
