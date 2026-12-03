# Decision log

| ID | Decision | Options considered | Choice and reason | Status |
| --- | --- | --- | --- | --- |
| DL-01 | Product concept | A: IA streaming + local PDFs, native · B: WebView wrapper of IA BookReader · C: multi-format engine | **A** — best value for cost; B has small web controls and no offline/local PDFs; C too large | Decided |
| DL-02 | Rendering | Android `PdfRenderer` + JPEG decode · PDFium wrapper · MuPDF | **PdfRenderer** — built in, no licence burden (MuPDF is AGPL, conflicts with Apache-2.0 — verify) | Decided |
| DL-03 | UI toolkit | Framework Views · Jetpack Compose · Flutter | **Framework Views**, no AndroidX — tiny APK, continues the prototype; revisit if contributors prefer Compose | Decided (revisit v2) |
| DL-04 | Internet Archive etiquette | Just ship · contact IA first · proxy server | Polite client now (X5) **and** owner emails info@archive.org before any store listing | **Open — owner** |
| DL-05 | Book direction default | IA `page-progression` · IIIF `viewingDirection` · language | **Owner (2026-12-03): RTL by default.** RTL language or `rl` → RTL; named non-RTL language → LTR; unknown + local PDFs → RTL; per-book override wins. Evidence: only 20/40 top Urdu IA texts carry `page-progression: rl`, and a manifest reported an Urdu book as LTR | Decided (superseded the language-first/LTR-fallback rule) |
| DL-06 | Storage | SharedPreferences JSON · SQLite | **SharedPreferences JSON** up to ~2,000 bookmarks; migrate to SQLite if > 300 KB | Decided |
| DL-07 | Requirement cards | All P0 now · first slice · just-in-time | 3 worked cards (F3.4, F2.3, F4.2) in the spec; rest just-in-time | Decided |
| DL-08 | Licence | Apache-2.0 · GPL-3.0 · MIT | **Apache-2.0** (permissive, patent grant, F-Droid/Play OK). Owner did not choose; kept as default | Proposed |
| DL-09 | Repository home | Owner's GitHub · new organisation | **Owner (2026-12-03): public repo `procoder-net/open-book-reader`** | Decided |
| DL-10 | Name / package | "Tafseer Reader" `com.moyeen.tafseer` · "Open Book Reader" `org.openbookreader` | **Open Book Reader**, `org.openbookreader` (owner: don't name it Tafseer). Optional: `io.github.<user>.openbookreader` for F-Droid | Decided |
| DL-11 | App UI language | Bilingual always · follow phone · English default + switch | **Owner: English by default**; Settings → Urdu (mirrored RTL) or Urdu + English | Decided |
| DL-12 | Visual language | Stock Material · custom | "Hand-bound book": binding #0F4C45, gilt #B8862B, vellum #F6F2E4; serif titles; gilt double rule under headers; one bottom-sheet component; dark reader toolbar | Decided |
| DL-13 | Prototype data migration | Migrate "tafseer" prefs · drop | **Dropped** — new package id means the prototype's data can't be read anyway | Decided |

Superseded: the prototype's single global RTL setting → per-book `rtl` (books in different scripts share one library).
