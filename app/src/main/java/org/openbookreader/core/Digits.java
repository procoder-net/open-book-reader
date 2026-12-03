// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

/** C5b: accept Western, Arabic-Indic (٠-٩) and Extended Arabic-Indic / Urdu (۰-۹) digits. */
public final class Digits {
    private Digits() { }

    public static String normalize(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '٠' && c <= '٩') b.append((char) ('0' + (c - '٠')));
            else if (c >= '۰' && c <= '۹') b.append((char) ('0' + (c - '۰')));
            else if (!Character.isWhitespace(c)) b.append(c);
        }
        return b.toString();
    }

    /** Parse a 1-based page number; returns -1 if invalid or outside 1..max. */
    public static int parsePage(String s, int max) {
        String n = normalize(s);
        if (n.isEmpty() || n.length() > 7) return -1;
        for (int i = 0; i < n.length(); i++) if (n.charAt(i) < '0' || n.charAt(i) > '9') return -1;
        int v = Integer.parseInt(n);
        return v >= 1 && v <= max ? v : -1;
    }
}
