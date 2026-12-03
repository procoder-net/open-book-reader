// SPDX-License-Identifier: Apache-2.0
package org.openbookreader.core;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Internet Archive endpoints (I1-I4) and response parsing. Pure Java + org.json. */
public final class Ia {
    private Ia() { }

    public static final String BASE = "https://archive.org";
    public static final String IIIF = "https://iiif.archive.org/iiif/3";
    public static final int ROWS = 30;
    /** Collections whose items are lent, not freely readable (L1). */
    static final String[] LENDING = {"inlibrary", "printdisabled", "lendinglibrary", "browserlending", "internetarchivebooks"};
    private static final int[] WIDTHS = {600, 800, 1000, 1200, 1600, 2000, 2800};

    // ------------------------------------------------------------------ search (I1)

    public static final class Hit {
        public final String id, title, creator, year, language;
        Hit(String id, String title, String creator, String year, String language) {
            this.id = id; this.title = title; this.creator = creator; this.year = year; this.language = language;
        }
    }

    public static final class SearchResult {
        public final int numFound;
        public final List<Hit> hits;
        SearchResult(int n, List<Hit> h) { numFound = n; hits = h; }
    }

    /** Remove Lucene syntax characters from user text so it can't change the query (X12). */
    public static String cleanTerms(String q) {
        if (q == null) return "";
        String s = q.replaceAll("[\\\\+\\-!(){}\\[\\]^\"~*?:/&|<>=]", " ");
        s = s.replaceAll("(?i)\\b(AND|OR|NOT)\\b", " ");
        return s.trim().replaceAll("\\s+", " ");
    }

    /** Language chip code -> query clause, or "" for All. */
    public static String languageClause(String code) {
        if (code == null || code.isEmpty() || code.equals("all")) return "";
        switch (code) {
            case "urd": return " AND language:(urd OR Urdu)";
            case "ara": return " AND language:(ara OR Arabic)";
            case "eng": return " AND language:(eng OR English)";
            case "hin": return " AND language:(hin OR Hindi)";
            case "per": return " AND language:(per OR fas OR Persian)";
            default: return " AND language:(" + cleanTerms(code) + ")";
        }
    }

    public static String searchQuery(String terms, String langCode) {
        StringBuilder q = new StringBuilder();
        String t = cleanTerms(terms);
        if (!t.isEmpty()) q.append('(').append(t).append(") AND ");
        q.append("mediatype:texts AND -access-restricted-item:true");
        q.append(" AND -collection:(inlibrary OR printdisabled OR lendinglibrary)");
        q.append(languageClause(langCode));
        return q.toString();
    }

    public static String searchUrl(String terms, String langCode, int page) {
        return BASE + "/advancedsearch.php?q=" + enc(searchQuery(terms, langCode))
                + "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator&fl%5B%5D=year&fl%5B%5D=language"
                + "&sort%5B%5D=downloads+desc&rows=" + ROWS + "&page=" + Math.max(1, page) + "&output=json";
    }

    public static SearchResult parseSearch(String json) throws JSONException {
        JSONObject r = new JSONObject(json).getJSONObject("response");
        JSONArray docs = r.optJSONArray("docs");
        List<Hit> hits = new ArrayList<>();
        if (docs != null) for (int i = 0; i < docs.length(); i++) {
            JSONObject d = docs.optJSONObject(i);
            if (d == null) continue;
            String id = str(d, "identifier");
            if (!IaIds.isValid(id)) continue;
            hits.add(new Hit(id, Sanitize.title(str(d, "title")), Sanitize.creator(str(d, "creator")),
                    Sanitize.text(str(d, "year"), 10), Sanitize.text(str(d, "language"), 40)));
        }
        return new SearchResult(r.optInt("numFound", hits.size()), hits);
    }

    // ------------------------------------------------------------------ metadata (I2 + L1)

    public static final class Item {
        public String id, title = "", creator = "", language = "", pageProgression = "", license = "";
        public String pdfName;      // remote name, never used as a local path (X10)
        public long pdfSize;
        public boolean hasPageImages;
        /** null = readable; otherwise a reason it must not be shown (L1). */
        public String blockedReason;
        public boolean defaultRtl() { return Direction.defaultRtl(language, pageProgression); }
    }

    public static String metadataUrl(String id) { return BASE + "/metadata/" + id; }

    public static Item parseMetadata(String id, String json) throws JSONException {
        Item it = new Item();
        it.id = id;
        JSONObject root = new JSONObject(json);
        if (root.length() == 0 || !root.has("metadata")) { it.blockedReason = "gone"; return it; }
        if (root.optBoolean("is_dark", false)) it.blockedReason = "dark";
        JSONObject md = root.getJSONObject("metadata");
        it.title = Sanitize.title(str(md, "title"));
        it.creator = Sanitize.creator(str(md, "creator"));
        it.language = Sanitize.text(joinAll(md, "language"), 60);
        it.pageProgression = Sanitize.text(str(md, "page-progression"), 4);
        it.license = Sanitize.text(str(md, "licenseurl"), 200);
        if ("true".equalsIgnoreCase(str(md, "access-restricted-item"))) it.blockedReason = "restricted";
        String coll = joinAll(md, "collection").toLowerCase(Locale.ROOT);
        for (String c : LENDING) if ((";" + coll + ";").contains(";" + c + ";")) it.blockedReason = "lending";
        JSONArray files = root.optJSONArray("files");
        int bestRank = 99;
        if (files != null) for (int i = 0; i < files.length(); i++) {
            JSONObject f = files.optJSONObject(i);
            if (f == null) continue;
            String name = f.optString("name", ""), fmt = f.optString("format", "");
            if (fmt.contains("JP2") || fmt.contains("Single Page Processed")) it.hasPageImages = true;
            if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) continue;
            int rank = fmt.equals("Text PDF") ? 0 : fmt.equals("Image Container PDF") ? 1
                    : fmt.equals("Additional Text PDF") ? 2 : 3;
            if (name.contains("/")) rank += 4;
            if (rank < bestRank) {
                bestRank = rank;
                it.pdfName = name;
                try { it.pdfSize = Long.parseLong(f.optString("size", "0")); } catch (NumberFormatException e) { it.pdfSize = 0; }
            }
        }
        if (it.title.isEmpty()) it.title = id;
        return it;
    }

    public static String downloadUrl(String id, String remoteName) {
        return BASE + "/download/" + id + "/" + IaIds.encodePath(remoteName);
    }

    // ------------------------------------------------------------------ manifest + pages (I3)

    public static final class Manifest {
        public int count;
        public String viewingDirection = "";
    }

    public static String manifestUrl(String id) { return IIIF + "/" + id + "/manifest.json"; }

    public static Manifest parseManifest(String json) throws JSONException {
        JSONObject m = new JSONObject(json);
        Manifest out = new Manifest();
        JSONArray items = m.optJSONArray("items");
        out.count = items == null ? 0 : items.length();
        out.viewingDirection = m.optString("viewingDirection", "");
        return out;
    }

    /** Snap a desired pixel width to the server-friendly bucket at or above it. */
    public static int widthBucket(int px) {
        for (int w : WIDTHS) if (px <= w) return w;
        return WIDTHS[WIDTHS.length - 1];
    }

    public static String pageUrl(String id, int index, int width) {
        return BASE + "/download/" + id + "/page/n" + index + "_w" + widthBucket(width) + ".jpg";
    }

    /** Small first-page image used as a cover (120-200 px; X5: tiny request). */
    public static String coverUrl(String id) { return BASE + "/download/" + id + "/page/n0_w200.jpg"; }

    // ------------------------------------------------------------------ helpers

    static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    /** String or first element of an array (X12: fields may be either). */
    static String str(JSONObject o, String k) {
        Object v = o.opt(k);
        if (v == null || v == JSONObject.NULL) return "";
        if (v instanceof JSONArray) { JSONArray a = (JSONArray) v; return a.length() == 0 ? "" : String.valueOf(a.opt(0)); }
        return String.valueOf(v);
    }

    static String joinAll(JSONObject o, String k) {
        Object v = o.opt(k);
        if (v == null || v == JSONObject.NULL) return "";
        if (v instanceof JSONArray) {
            JSONArray a = (JSONArray) v;
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < a.length(); i++) { if (i > 0) b.append(';'); b.append(a.opt(i)); }
            return b.toString();
        }
        return String.valueOf(v);
    }
}
