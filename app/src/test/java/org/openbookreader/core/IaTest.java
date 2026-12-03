package org.openbookreader.core;

import org.junit.Test;
import static org.junit.Assert.*;

/** Contract tests against recorded archive.org responses (E-I1, E-I2, E-I3, E-F2.3-6, E-L1). */
public class IaTest {
    @Test public void searchParsesRecordedResponse() throws Exception {
        Ia.SearchResult r = Ia.parseSearch(Fx.read("search_jawahir.json"));
        assertEquals(40, r.numFound);
        assertEquals(10, r.hits.size());
        assertTrue(r.hits.stream().anyMatch(h -> h.language.equals("urd")));
        for (Ia.Hit h : r.hits) assertTrue(IaIds.isValid(h.id));
    }
    @Test public void emptySearch() throws Exception {
        Ia.SearchResult r = Ia.parseSearch(Fx.read("search_empty.json"));
        assertEquals(0, r.numFound); assertTrue(r.hits.isEmpty());
    }
    @Test public void searchQueryExcludesRestrictedAndLending() {
        String q = Ia.searchQuery("tafseer", "urd");
        assertTrue(q.contains("-access-restricted-item:true"));
        assertTrue(q.contains("-collection:(inlibrary OR printdisabled OR lendinglibrary)"));
        assertTrue(q.contains("language:(urd OR Urdu)"));
    }
    @Test public void queryInjectionIsNeutralised() {
        String q = Ia.searchQuery("x) OR collection:(inlibrary", "all");
        assertFalse(q.contains("OR collection:(inlibrary"));
        assertTrue(q.startsWith("(x inlibrary)") || q.startsWith("(x collection inlibrary)"));
    }
    @Test public void urduScriptQueryIsEncoded() {
        String u = Ia.searchUrl("تفسیر", "urd", 1);
        assertTrue(u.contains("%D8%AA%D9%81%D8%B3%DB%8C%D8%B1"));
        assertTrue(u.startsWith("https://archive.org/advancedsearch.php?q="));
    }
    @Test public void metadataPicksPdfAndDirection() throws Exception {
        Ia.Item it = Ia.parseMetadata("in.ernet.dli.2015.374732", Fx.read("metadata_dli_urdu.json"));
        assertNull(it.blockedReason);
        assertEquals("Jawahir Ul Quran", it.title);
        assertEquals("2015.374732.Jawahir-Ul.pdf", it.pdfName); // Image Container PDF beats Additional Text PDF
        assertEquals(5418402L, it.pdfSize);
        assertTrue(it.hasPageImages);
        assertTrue(it.defaultRtl());
    }
    @Test public void itemWithoutFilesHasNoPdfOrImages() throws Exception {
        Ia.Item it = Ia.parseMetadata("tafseer_jawahir_ul_quran_vol_1_2_3_part1", Fx.read("metadata_nofiles.json"));
        assertNull(it.pdfName); assertFalse(it.hasPageImages); assertTrue(it.defaultRtl());
    }
    @Test public void rightsGateStates() throws Exception {
        assertEquals("gone", Ia.parseMetadata("x", "{}").blockedReason);
        assertEquals("dark", Ia.parseMetadata("x", "{\"is_dark\":true,\"metadata\":{}}").blockedReason);
        assertEquals("restricted", Ia.parseMetadata("x", "{\"metadata\":{\"access-restricted-item\":\"true\"}}").blockedReason);
        assertEquals("lending", Ia.parseMetadata("x", "{\"metadata\":{\"collection\":[\"books\",\"inlibrary\"]}}").blockedReason);
        assertNull(Ia.parseMetadata("x", "{\"metadata\":{\"collection\":\"digitallibraryindia\"}}").blockedReason);
    }
    @Test public void arrayTitlesAndLanguagesAccepted() throws Exception {
        Ia.Item it = Ia.parseMetadata("x", "{\"metadata\":{\"title\":[\"T1\",\"T2\"],\"language\":[\"eng\",\"urd\"]}}");
        assertEquals("T1", it.title); assertTrue(it.defaultRtl());
    }
    @Test public void manifestCountAndDirection() throws Exception {
        Ia.Manifest m = Ia.parseManifest(Fx.read("manifest_dli_urdu.json"));
        assertEquals(92, m.count);
        assertEquals("left-to-right", m.viewingDirection); // metadata is wrong for this Urdu book -> language rule wins (DL-05)
    }
    @Test public void pageUrlsAndBuckets() {
        assertEquals("https://archive.org/download/in.ernet.dli.2015.374732/page/n0_w1200.jpg", Ia.pageUrl("in.ernet.dli.2015.374732", 0, 1080));
        assertEquals(600, Ia.widthBucket(1)); assertEquals(1600, Ia.widthBucket(1600)); assertEquals(2800, Ia.widthBucket(99999));
    }
    @Test public void downloadUrlEncodesName() {
        assertEquals("https://archive.org/download/x/My%20Book.pdf", Ia.downloadUrl("x", "My Book.pdf"));
    }
}
