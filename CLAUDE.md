# Open Book Reader — project context for developers and AI assistants

Read this first. Then `docs/CONTEXT.md` (why/who), `docs/ARCHITECTURE.md` (how), `docs/TESTING.md`
(what is proven and what is not), `docs/REQUIREMENTS.md` (status of every requirement).

## What this is

A free, open-source (Apache-2.0) Android reader for **old and scanned books** — Internet Archive books
(streamed page by page or saved offline) and the user's own PDFs. Designed first for **older readers**
and **right-to-left books** (Urdu, Arabic, Persian), with full left-to-right support.

It began on 2026-11-30 as "Tafseer Reader", a one-off app so elderly family members could read a
scanned Urdu tafseer (Jawahir ul Quran, 4 PDFs, 565 MB, ~1,480 pages). On 2026-12-03 it was generalised,
specified, renamed and prepared for open source.

## Owner decisions (do not change without asking the owner)

- **Books default to right-to-left.** Unknown language and all local PDFs → RTL. A named non-RTL language
  (English, Hindi…) → LTR. User can flip any book in one tap; that wins.
- **App UI defaults to English** (LTR layout). Settings → App language offers Urdu (whole app mirrored RTL)
  or Urdu + English. Book direction is independent of UI language.
- **Elderly-first**: big targets (≥ 48 dp, main actions ≥ 64 dp), always-visible Menu button in the reader,
  plain messages that say how to fix things, few settings.
- **Open source**, no accounts, no ads, no analytics, no backup. Only archive.org is contacted.
- Name: **Open Book Reader**, package `org.openbookreader`. Do not use "Tafseer" in app naming.

## Commands

```bash
./gradlew testDebugUnitTest     # 75 JVM unit tests, < 30 s, no device
./gradlew assembleDebug         # app/build/outputs/apk/debug/app-debug.apk (~110 KB)
python3 tools/make_stress_pdfs.py <dir>   # synthetic stress PDFs (3,000 pages, giant pages, corrupt…)
OBR_SERIAL=<adb serial> python3 tools/rtl_ltr_e2e.py   # RTL/LTR matrix (default emulator-5554; macOS SDK path)
python3 tools/stress_e2e.py [filter]      # stress run on books already in the app's library
python3 tools/gen_scenarios.py  # regenerates docs/scenarios.csv (pairwise, seed 7)
```

Requires JDK 17 and Android SDK platform 34. No third-party runtime libraries (framework Views only,
no AndroidX). Test-only deps: junit 4.13.2, org.json.

## Code map

- `app/src/main/java/org/openbookreader/core/` — **pure Java, unit-tested on the JVM**:
  `Direction` (RTL default rule), `PageTurn` (swipe/arrow rule, absolute left/right), `Digits`
  (٠-٩ / ۰-۹), `Sanitize` (untrusted metadata), `IaIds` (safe ids/paths), `Ia` (archive.org URLs + parsers +
  rights gate), `Http`/`UrlHttp` (HTTPS, archive.org hosts only), `RateLimiter` (1 req/s, burst 3,
  Retry-After, jitter, circuit), `DiskCache`, `PageFetcher`, `Book`, `Library` (books, progress,
  bookmarks, undo), `Shelves`.
- `app/src/main/java/org/openbookreader/ui/` — Android screens: `MainActivity` (library),
  `SearchActivity` (+ book sheet, downloads), `ReaderActivity`, `PageView` (zoom/pan/swipe),
  `ThumbsActivity`, `BookmarksActivity`, `SettingsActivity`, `AboutActivity`; `Sheet` (the one bottom-sheet
  component for every menu/dialog), `UI` (design tokens, bilingual `bi()`/`pick()`), `Msg` (all messages as
  Urdu\nEnglish pairs), `Settings`, `Services` (singletons), `PdfPageSource`/`IaPageSource` (the
  `PageSource` port), `Downloads`, `Covers`.
- `app/src/test/` — unit tests + recorded archive.org fixtures (`resources/fixtures`).
- `app/src/main/assets/shelves.json` — featured shelves (config, not code).

## Conventions (enforced in review/CI)

1. Logic goes in `core/` with a JVM test; UI code stays thin.
2. Every user-facing string is an `"Urdu\nEnglish"` pair passed through `UI.bi()` / `UI.pick()` /
   `UI.toast()` so the App-language setting works. Use `UI.pageOf()` for page labels.
3. Anything that moves through pages follows `book.rtl` and uses **absolute** left/right in the reader
   (the reader bottom bar is forced `LAYOUT_DIRECTION_LTR`). Never use start/end there.
4. All archive.org requests go through the shared `RateLimiter` (via `PageFetcher` or `IaClient`).
5. Use `Sheet.menu/confirm/input/waiting` — never `AlertDialog`.
6. No book content in the repo; no file > 1 MB; `// SPDX-License-Identifier: Apache-2.0` on main sources;
   only the launcher activity exported.
7. Untrusted input (IA metadata, file names, PDFs) is sanitised/validated; hostile PDFs must show a
   message (locked / damaged), never crash.

## Status in one line

v0.2.1, public at github.com/procoder-net/open-book-reader. 75 unit tests + RTL/LTR matrix (36/36 emulator, 40/40 real phone) + stress runs pass; mutation
check 17/17. **Not yet**: real elderly-user testing, low-end phone run (first real phone run done on a Galaxy Z Fold), pinch/double-tap/TalkBack/font-scale
automated tests, isolated PDF renderer + fuzzing, export/import, translation resources, GitHub publish.
See `docs/TESTING.md` and `docs/ROADMAP.md`.
