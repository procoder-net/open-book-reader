// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import java.util.Locale;
import java.util.Set;

/** F5.2 / DL-05: decide a book's default reading direction. Language first, then page-progression, else LTR. */
public final class Direction {
    private Direction() { }

    private static final Set<String> RTL = Set.of(
            "urd", "ur", "urdu", "ara", "ar", "arabic", "fas", "per", "fa", "persian", "farsi",
            "pus", "ps", "pashto", "snd", "sd", "sindhi", "heb", "he", "hebrew", "yid", "yi", "yiddish",
            "uig", "ug", "uighur", "uyghur", "kur", "ckb", "kurdish", "sorani", "div", "dv", "dhivehi");

    /** True if this language tag/name is written right-to-left. */
    public static boolean isRtlLanguage(String lang) {
        if (lang == null) return false;
        String l = lang.trim().toLowerCase(Locale.ROOT);
        if (l.isEmpty()) return false;
        int cut = l.indexOf('-');
        if (cut > 0) l = l.substring(0, cut);
        return RTL.contains(l);
    }

    /**
     * Default direction for a new book (owner decision: RTL is the default).
     * RTL language -> RTL; a clearly named non-RTL language -> LTR; unknown or empty -> RTL.
     * page-progression "lr" alone does not make a book LTR, because IA metadata is often wrong.
     */
    public static boolean defaultRtl(String language, String pageProgression) {
        return defaultRtl(language, pageProgression, true);
    }

    /** Same rule, with the user's default for books whose language is unknown (Settings). */
    public static boolean defaultRtl(String language, String pageProgression, boolean fallbackRtl) {
        if (language == null || language.isBlank()) return fallbackRtl;
        boolean anyKnown = false;
        for (String part : language.split("[;,/]")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            if (isRtlLanguage(p)) return true;
            anyKnown = true;
        }
        if ("rl".equalsIgnoreCase(pageProgression == null ? "" : pageProgression.trim())) return true;
        return anyKnown ? false : fallbackRtl;
    }

    /** Local PDFs carry no language: default RTL (owner decision); the user can flip it in one tap. */
    public static boolean guessRtlFromFileName(String name) { return true; }
}
