# Architecture

A single Android app module, Java 17, minSdk 24, targetSdk 34, framework Views only (no AndroidX, no
third-party runtime libraries). Logic that can be tested without a phone lives in `core/` and is covered
by JVM unit tests; `ui/` is thin Android code.

```
                  ┌──────────────────────────── ui/ (Android) ────────────────────────────┐
  Launcher ──►  MainActivity ──► SearchActivity ──► book sheet (Sheet.menu) ──► Downloads
                    │                 │
                    ▼                 ▼
               ReaderActivity ◄── BookmarksActivity / ThumbsActivity / SettingsActivity
                    │ talks only to the PageSource port
          ┌─────────┴──────────┐
     PdfPageSource         IaPageSource ──► PageFetcher ──► DiskCache
     (PdfRenderer)                              │
                                                ▼
                  ┌──────────────────── core/ (pure Java) ───────────────────┐
                  RateLimiter ◄── IaClient/PageFetcher ──► Http (UrlHttp: HTTPS, archive.org only)
                  Ia (URLs, parsers, rights gate) · Direction · PageTurn · Digits · Sanitize · IaIds
                  Library (books, progress, bookmarks, undo) over KeyValue (SharedPreferences)
```

## Ports (swappable parts)

| Port | Implementations | Used by |
| --- | --- | --- |
| `PageSource` (`count`, `render(i, widthPx)`, `isRemote`, `close`) | `PdfPageSource` (local or downloaded PDF), `IaPageSource` (streamed IA pages) | Reader, thumbnails, covers |
| `Http` (`get(url)` → code, body, Retry-After) | `UrlHttp` (real), `Fx.FakeHttp` (tests) | `PageFetcher`, `IaClient` |
| `KeyValue` | `PrefsKv` (SharedPreferences), `Fx.MapKv` (tests) | `Library` |
| `RateLimiter.Clock`, `PageFetcher.Sleeper` | system clock / `Thread::sleep`, fakes in tests | limiter, fetcher |

To add a new book source (e.g. Project Gutenberg or your own server): implement `PageSource`, add a
search parser like `Ia.parseSearch`, and add a path in the book sheet. The reader needs no change.

## Data model (system of record = the app)

`Book`: `id` (`pdf:<uri>` or `ia:<identifier>`), `kind`, `title`, `creator`, `language`, `rtl`, `pages`,
`uri` / `iaId` / `localPath`, `downloadId`, `downloadState` (`none | downloading | waitingForWifi |
downloaded | failed`), `openFailures`, `lastOpened`, `added`, `lastChecked`, `blocked`.

`Library` stores (SharedPreferences, JSON): `books`, `last:<bookId>` (page index), `lastBook`,
`bookmarks` (bookId, page, label ≤ 60 chars, time; newest first). `remove()` returns a `Removed`
snapshot so `undoRemove()` restores the book, progress and every bookmark.

Settings (`ui` prefs): `appLanguage` (`en` default | `ur` | `both`), `defaultRtl` (true), `largeText`,
`night`, `volumeKeys` (true), `wifiOnly` (true), plus `hintCount`, `searchLang`.

## Key flows

**Open a book** (`ReaderActivity.openSource`, background thread):
1. IA book: if the last rights check is older than 1 day, fetch metadata → `Ia.parseMetadata` →
   blocked (restricted / lending / dark / gone) ⇒ purge cached pages, show "no longer available".
2. Downloaded copy present ⇒ `PdfPageSource(localPath)`; if it fails, fall back to streaming.
3. Streamed ⇒ page count from the IIIF manifest (cached in `book.pages`) ⇒ `IaPageSource`.
4. Local PDF ⇒ `PdfPageSource(uri)`; locked ⇒ "This PDF is locked"; damaged/empty ⇒ "This PDF is
   damaged…"; missing ⇒ "This file was moved. Find it again". `openFailures` counts failures; a book that
   failed twice is not offered on the Continue card.

**Show a page** (`showPage`): bitmap LRU (bytes budget = min(25% of memory class, 64 MB)) → for IA, disk
cache → otherwise render on a single background thread, then prefetch ±1 (skipped when Data Saver is on
for remote books). After 300 ms of zoom idle, re-render the current page at up to 2,800 px for sharp text;
a token discards stale renders. `onTrimMemory` keeps only the current page.

**Fetch an IA page** (`PageFetcher.fetch`): disk cache hit ⇒ no network. Otherwise wait on the shared
token bucket → GET `https://archive.org/download/{id}/page/n{i}_w{bucket}.jpg` → must be an image (JPEG/PNG/WebP
magic) → cache. 404 ⇒ missing page; 451/401 ⇒ blocked; 403/429/5xx ⇒ backoff (Retry-After or full
jitter 2–30 s); 3 consecutive refusals ⇒ 10-minute circuit. JPEGs are bounds-checked and down-sampled
(≤ 12 MP, long edge ≤ 2,800 px) before decoding.

**Page turn** (`PageTurn.decide`): horizontal fling > 12% of width and > 1.3 × vertical movement. RTL book:
finger to the right = next. When zoomed, a turn happens only if the gesture began at that edge of the
page. Next/Previous buttons are placed by absolute screen side (`nextIsLeft = rtl`).

**Search** (`SearchActivity`): `Ia.searchQuery` strips Lucene syntax from user text, adds
`mediatype:texts`, `-access-restricted-item:true`, `-collection:(inlibrary OR printdisabled OR
lendinglibrary)` and the language clause; 0 hits in a language ⇒ automatic retry with All. Covers are
first-page images at ≈200 px, at most 12 per results screen.

**Download** (`Downloads`): checks free space (size + 200 MB), saves to app storage
(`getExternalFilesDir("books")/{id}.pdf` — the remote name is never used as a path), Wi-Fi-only by default,
then on completion verifies our own download id, the `%PDF-` header and size ±1% of metadata.

## State machines

| Book state ↓ / event → | add | open | download | done | file missing | remove |
| --- | --- | --- | --- | --- | --- | --- |
| (none) | → in library | — | — | — | — | — |
| in library | dedupe | → reading | → downloading | — | → missing (local) | → none (Undo 10 s) |
| downloading / waiting for Wi-Fi | — | streams meanwhile | "already downloading" | verify → downloaded or failed | → failed | cancel + remove |
| downloaded | — | offline file | — | — | → streamed fallback | delete file + entry |
| missing | re-add | message "Find it again" | — | — | — | → none |

Page load: idle → loading → shown | failed (message + tap to retry). A sharper bitmap for the same page
replaces the view without moving it.

## Security and privacy controls

HTTPS only (network security config, system CAs), archive.org hosts only (`UrlHttp.allowedHost`, redirects
re-checked), `allowBackup=false`, only the launcher activity exported, IA identifiers validated
(`^[A-Za-z0-9][A-Za-z0-9._-]{0,99}$`, no `..`), canonical-path checks for files, metadata sanitised (control
and bidi-override characters stripped, length caps), responses capped at 40 MB, hostile PDFs caught.

## Design system (summary — see DESIGN.md)

Binding #0F4C45, gilt #B8862B, vellum #F6F2E4, ink #1B1F1D, muted #5E625C, madder #9E2A2B. Serif titles.
One gilt double rule under headers (the signature). `Sheet` for every menu/confirmation/form. Dark
see-through reader toolbar so the page stays brightest.
