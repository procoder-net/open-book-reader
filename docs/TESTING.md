# Testing: what is proven, how to reproduce it, and what is not tested yet

Last full run: **2026-12-03**, app v0.2.0, Pixel 6 emulator (API 34, arm64) on an Apple M4 Max Mac.

| Layer | What | Result |
| --- | --- | --- |
| Unit (JVM) | 75 tests over `core/` | **75/75 pass**, < 30 s |
| Mutation check | 17 deliberately injected bugs | **17/17 caught** |
| E2E RTL/LTR matrix | 2 books × 2 UI languages × 9 checks on the emulator | **36/36 pass** |
| Stress | 10 PDFs (4 large real, 3 synthetic, 3 hostile) | **10/10 pass** after 2 fixes |
| Manual emulator checks | Search, shelves, book sheet, streaming, save offline, sheets, settings, redesign | Pass (by eye) |
| **Real phone** (Samsung Galaxy Z Fold SM-F971U, Android 17, 11 GB RAM) | Unit + RTL/LTR matrix + stress on 5 large PDFs + streaming | **Pass** — see section 0 |
| Real elderly users | — | **Not done** |

## 0. Real phone run (2026-12-03, v0.2.1)

Connected over USB; scripts run with `OBR_SERIAL=RFGL83QQMNZ`. Cover screen, 1248 × 1972.

| Check | Result |
| --- | --- |
| Install + cold start | OK, 188 ms to first frame, no crash |
| RTL/LTR matrix (`tools/rtl_ltr_e2e.py`) | **40/40** incl. the "flip back restored" check (log: `test-results/rtl_ltr_e2e_phone_SM-F971U_2026-12-03.log`) |
| Stress: Tafseer Muqaddimah 25 MB / Part 1 196 MB / Part 2 181 MB / Part 3 164 MB / 3,000-page PDF | **5/5 pass**: first page 21–46 ms, uncached p95 21–88 ms, cached ≤ 1 ms, PSS 314–395 MB, 0 crashes |
| Stress: giant page, mixed sizes, locked, corrupt, empty | Not re-run on the phone (run stopped by owner); passed on the emulator (section 3) |
| Streaming from archive.org on home Wi-Fi | Works. First page of a new book ≈ 2.5–5.4 s, later pages ≈ 2–2.6 s uncached; archive.org itself takes ≈ 2.5–3 s per page image and only serves the original or half size, so the app can't speed this up. Prefetch hides it when reading in order. |

Bugs found on the phone and fixed in 0.2.1: `lastOpened` overwritten by a stale book copy (new unit test);
Urdu shown in English mode in five places plus chip accessibility labels. Script fixes: device from
`OBR_SERIAL`, screen centre from `wm size`, slow-drag library scrolling (the emulator-tuned fling skipped
books on this phone). Note: on this phone the Settings default direction had been switched to
left-to-right by hand; new PDFs follow that setting, as designed.


## 1. Unit tests (`./gradlew testDebugUnitTest`)

All deterministic; no device or network needed. Fakes in `app/src/test/java/org/openbookreader/core/Fx.java`.

| Test class | Eval IDs | Covers | Cases |
| --- | --- | --- | --- |
| `DirectionTest` | E-F5.2-1..10 | Default direction rule incl. owner rule "unknown → RTL", named LTR languages, multi-language, `page-progression: rl`, local PDFs | 10 |
| `PageTurnTest` | E-F3.4-1..9 | RTL/LTR swipe decision table, 12% boundary (exact vs +1 px), diagonal = pan, zoomed edge rule, absolute Next side, zero width | 9 |
| `DigitsTest` | E-F3.8-1..6 | Western, Urdu ۰-۹, Arabic ٠-٩ digits, range, junk, spaces | 6 |
| `SanitizeTest` | E-X12-1..8 | Bidi overrides, isolates, control chars, length caps, Urdu kept, HTML kept as text | 8 |
| `IaIdsTest` | E-X10-1..4 | 26 hostile identifiers rejected, path escapes blocked, URL path encoding | 4 |
| `IaTest` | E-I1/I2/I3/L1 | Contract tests on recorded archive.org responses: search, empty search, query filters, query injection, Urdu-script encoding, metadata PDF choice + direction, item without files, rights-gate states (gone/dark/restricted/lending), array fields, IIIF manifest count, page and download URLs | 12 |
| `RateLimiterTest` | E-X5-1..5 | Burst 3 then 1/s, Retry-After + cap, jitter bounds, circuit after 3 refusals, **10-minute abuse simulation ≤ 603 requests** | 5 |
| `DiskCacheTest` | E-F2.5-1..3 | Size cap evicts oldest, purge one book, hostile keys stay inside | 3 |
| `PageFetcherTest` | E-F2.3-1..7 | Cache hit = 0 requests, 429×2 then success (≥ 6 s backoff), 404, offline, HTML instead of image (not cached), 451 blocked, invalid id never requested | 7 |
| `LibraryTest` | E-F1/F4 | Dedupe, resume after restart, named bookmarks newest-first + replace, 60-char cap, empty label, remove, **remove + Undo restores 100%**, 2,000 bookmarks < 500 ms, per-book direction persists | 9 |
| `ShelvesTest` | E-F6.8-1 | Shipped shelves asset parses; every shelf builds a valid query | 1 |

Recorded fixtures (`app/src/test/resources/fixtures`, captured 2026-12-03 from live archive.org): search
for "jawahir ul quran" (40 hits), an empty search, metadata for `in.ernet.dli.2015.374732` (Urdu, has
PDF + page images), metadata for an item with no files, and the IIIF manifest (92 pages; note it reports
left-to-right for an Urdu book — why the app trusts language over metadata).

### Mutation check (17/17)

Each mutation was applied to the source, the unit tests run, then reverted. Caught: RTL rule flipped;
12% boundary `<=` → `<`; zoom-edge rule removed; unknown language → LTR; cache bypassed; no backoff on
429; non-images cached; burst limit removed; Retry-After ignored; circuit breaker removed; lending items
not blocked; restricted filter removed from search; bidi overrides kept; `..` allowed in ids; 60-char
bookmark cap removed; Undo losing bookmarks; cache evicting newest first. (An 18th, "Urdu digits
removed", did not apply because of a quoting mismatch in the mutation script and is not counted.)

## 2. End-to-end RTL/LTR matrix (`tools/rtl_ltr_e2e.py`) — 36/36

Drives the real app on the emulator with `adb` + `uiautomator`, reading the page number from the page
view's accessibility label ("Page n of N"). Books: an Urdu PDF collection saved offline (RTL) and
*Animal Farm* streamed from archive.org (LTR). UI languages: English and Urdu (via
`cmd locale set-app-locales`, which mirrors the app's layout).

| Check | RTL book, English UI | LTR book, English UI | RTL book, Urdu UI | LTR book, Urdu UI |
| --- | --- | --- | --- | --- |
| Go to page 20 | pass | pass | pass | pass |
| Finger swipes right | next (+1) | previous (−1) | next (+1) | previous (−1) |
| Finger swipes left | previous | next | previous | next |
| Next button sits on | left | right | left | right |
| Tap Next / Previous | +1 / −1 | +1 / −1 | +1 / −1 | +1 / −1 |
| Volume-down | next | next | next | next |
| After flipping direction: swipe right | previous | next | previous | next |
| After flipping: Next side | right | left | right | left |

Log: `docs/test-results/rtl_ltr_e2e_2026-12-03.log`.

**Known script defect (fixed in the script, not re-run yet):** the last "flip back" step could not find the
More button and the script stopped, leaving two books flipped. The app's flip was verified by hand from the
library. The script now asserts "after flip-back: Next side restored". Re-run it to confirm.

## 3. Stress run (`tools/stress_e2e.py`) — 10/10

Per book: open; 50 rapid page turns (volume-key spam); 10 random Go-to-page jumps; zoom ×2 with hi-res
re-render; Fit; open the thumbnail grid and fling 5 times. Timings are from the app's own log
(`OBR shown page=… ms=…`), memory from `dumpsys meminfo`, crashes/ANRs from logcat.

| File | Size / pages | First page | Uncached p50 / p95 | Cached p95 | Memory (PSS) | Result |
| --- | --- | --- | --- | --- | --- | --- |
| Tafseer Muqaddimah | 25 MB / 80 | 33 ms | 33 / 35 ms | 1 ms | 156 MB | pass |
| Tafseer Part 1 | 196 MB / 490 | 35 ms | 34 / 101 ms | 1 ms | 157 MB | pass |
| Tafseer Part 2 | 181 MB / 462 | 32 ms | 34 / 93 ms | 1 ms | 155 MB | pass |
| Tafseer Part 3 | 164 MB / 451 | 32 ms | 34 / 92 ms | 1 ms | 137 MB | pass |
| `stress_3000_pages.pdf` | 1.2 MB / 3,000 | 34 ms | 17 / 34 ms | 0 ms | 175 MB | pass |
| `stress_giant_page.pdf` (14,400 pt) | 3 | 27 ms | 27 / 27 ms | 0 ms | 110 MB | pass (bitmap capped at 2,800 px) |
| `stress_mixed_sizes.pdf` | 60 | 28 ms | 16 / 28 ms | 1 ms | 167 MB | pass |
| `stress_locked.pdf` (AES-256) | 60 | — | — | — | — | "This PDF is locked" (verified by hand) |
| `stress_corrupt.pdf` | 4 KB | — | — | — | — | "This PDF is damaged or is not a real PDF" (after fix) |
| `stress_empty.pdf` | 0 B | — | — | — | — | same damaged message (after fix) |

0 crashes and 0 ANRs. Logs: `docs/test-results/stress_*`. Generate the synthetic files with
`python3 tools/make_stress_pdfs.py <dir>` (+ `qpdf --encrypt userpw ownerpw 256 -- in.pdf stress_locked.pdf`).

**Bugs found by the stress run (fixed):**
1. The library rebuilt itself every 3 s to refresh download progress, jumping the list back to the top
   (an elderly reader would keep losing their scroll). Now it refreshes only while a download is running
   and keeps the scroll position.
2. Corrupt and empty PDFs said "This file was moved", which is misleading. Now they say the PDF is damaged.

**Script caveat:** the automated check for the locked file matched the word "locked" in the book's title;
the real message was then confirmed by hand.

## 4. Manual emulator checks (by eye, with screenshots in `docs/screenshots/`)

Library (English default), search with shelves (Quran & Tafseer shelf returned 505 Urdu books), book
sheet, Read now (streamed Urdu book renders sharply, RTL), Save for offline (owner downloaded a book),
reader toolbar for LTR and RTL books, More / book menu / Go to page bottom sheets, zoom `+ − Fit`, drag to
pan, zoom kept across pages starting at the top-right, Settings, locked and damaged PDF messages.

## 5. Not tested yet (honest list)

| Gap | Why it matters | Plan |
| --- | --- | --- |
| **Real elderly readers** (assumption A2) | The whole point; highest risk | 5 moderated sessions (2 Urdu, 1 Arabic, 2 English); success = ≥ 4/5 find a book in ≤ 3 tries, J1–J6 within tap budgets |
| **Low-end phone** (gate G4) | All numbers are from a very fast emulator; expect 5–20× slower renders | Run `stress_e2e.py` on a budget device (2–3 GB RAM) |
| Pinch-zoom and double-tap | Emulator tooling can't do two fingers / fast double taps | Instrumented test with `MotionEvent` injection, or manual on device |
| TalkBack journeys, 200% font, contrast | Accessibility (X1, X14, X15) | Accessibility Scanner + screenshot tests at font scale 1.0/1.3/2.0 |
| App-language switch (English / Urdu / both) | Added last; checked by eye only | Add to the E2E matrix |
| Download completing on Wi-Fi-only; Data Saver | Real network conditions | Manual on device; emulator network profiles |
| Hours-long reading, battery | Screen-on timeout, memory over time | Soak test |
| Hostile-PDF fuzzing; isolated renderer (X8) | Native PDF renderer is an attack surface | 500 mutated PDFs; `isolatedProcess` renderer |
| IA rate tolerance (A3) | IA could throttle many installs | Email info@archive.org; monitor 429s |
| Release build size (X6 ≤ 150 KB) | Debug APK is ~175 KB | Measure an R8 release build |
| Re-run of the fixed RTL/LTR script | Confirms flip-back assertion | `python3 tools/rtl_ltr_e2e.py` |

## How to reproduce on your Mac

1. Start an emulator (`emulator -avd <phone avd>`), install: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
2. Push books: `adb push my.pdf /sdcard/Download/Books/`; in the app: Add my PDFs → A whole folder → Download/Books.
3. Search on the emulator for any English book (e.g. "Animal Farm") and add it, plus one Urdu book.
4. `python3 tools/rtl_ltr_e2e.py` and `python3 tools/stress_e2e.py` (`tools/tap.py dump|tap|shot|crash` helps
   drive the UI by visible text). Both scripts assume `~/Library/Android/sdk/platform-tools/adb` and
   `emulator-5554`; edit `ADB`/`S` at the top otherwise.
