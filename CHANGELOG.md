# Changelog

## 0.2.1 — 2026-12-03

First run on a real phone (Samsung Galaxy Z Fold, Android 17) and first public release.

- Fixed: "last opened" was never saved — the reader overwrote it with a stale copy of the book, so the
  library's recent order and Continue card could be wrong. New unit test covers it.
- Fixed: Urdu text shown in English mode — the zoom "Fit" chip, the bookmark list's page line, the
  bookmark-name hint, the "Get help" share title and the About page headings. Language chips' screen-reader
  labels now follow the App-language setting too.
- About → Source code and the HTTP User-Agent now point to the real repository.
- Test scripts take the device from `OBR_SERIAL` (and `OBR_DISPLAY` for screenshots on multi-screen
  phones), find the screen centre on any phone, and scroll the library without skipping books.
- Tests: 75 unit tests; RTL/LTR matrix 40/40 on the phone; stress run on the phone (see docs/TESTING.md).

## 0.2.0 — 2026-12-03

First open-source version, renamed **Open Book Reader** (`org.openbookreader`).

- Internet Archive: search with language chips, featured shelves, zero-hit fallback, book sheet, page
  streaming with disk cache, save for offline (verified PDF), rights gate.
- Reader: full screen, always-visible Menu, pinch/double-tap/`+ − Fit` zoom kept across pages, sharp
  re-render, back-gesture protection, Go to page with Urdu/Arabic digits, slider with steps, thumbnails,
  night colours, volume keys, Normal view, Get help.
- Directions: per-book RTL/LTR, RTL by default; all controls follow the book; app chrome independent.
- Languages: app UI in English (default), Urdu (mirrored) or both.
- Settings page; bottom-sheet menus and dialogs everywhere; "hand-bound book" redesign with covers and
  progress lines.
- Safety: polite archive.org client (rate limit, Retry-After, jitter, circuit), safe ids/paths, sanitised
  metadata, memory budget, locked/damaged PDF messages, HTTPS only, no backup or tracking.
- Tests: 74 unit tests, 17/17 mutation check, 36-check RTL/LTR emulator matrix, 10-file stress run.
- Fixed (found by stress testing): library jumping to the top every 3 s; damaged PDFs reported as "moved".

## 0.1.0 — 2026-11-30 (prototype "Tafseer Reader", not released)

Single-purpose reader for four scanned Urdu tafseer PDFs: big buttons, RTL page turning, go to page,
named bookmarks, resume, thumbnails, full-screen zoom.
