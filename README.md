# Open Book Reader

A free, open-source Android reader for **old and scanned books**: Internet Archive books and your own PDFs,
designed first for **older readers** and for **right-to-left books** (Urdu, Arabic, Persian), with full
left-to-right support too.

> Independent app — not affiliated with or endorsed by the Internet Archive.

<p>
<img src="docs/screenshots/12-phone-reader-english.jpg" width="200" alt="Reading Pride and Prejudice (1894) left-to-right, with the reader controls shown">
<img src="docs/screenshots/10-phone-search-english.jpg" width="200" alt="Searching the Internet Archive for English books">
<img src="docs/screenshots/11-phone-book-sheet.jpg" width="200" alt="Book sheet: Read now, Save for offline, Add to my books">
<img src="docs/screenshots/03-reader-rtl-urdu-book.jpg" width="200" alt="Reading an Urdu book right-to-left">
</p>

<sub>Screenshots from a Samsung Galaxy Z Fold (Android 17). The English book is the public-domain 1894
illustrated edition of <i>Pride and Prejudice</i>, streamed page by page from the Internet Archive.</sub>

## Why we built this

It started with one family and one book. Elderly relatives wanted to read an old scanned Urdu tafseer
(Jawahir ul Quran: four scanned PDFs, 565 MB, about 1,480 pages) on their phones. Every PDF app we tried
let them down: tiny buttons, pages turning the wrong way for an Urdu book, zoom resetting on every page,
and no easy way to get back to where they stopped.

So we built a small reader that does those few things well: big, calm controls; right-to-left page
turning; zoom that stays put; go to any page; named bookmarks; and it always reopens where you left off.
It then grew into a general reader for **any old or scanned book**, because the same problems hit
anyone reading scans on a phone, and the Internet Archive holds millions of them for free.

Most reading apps assume young eyes, left-to-right books and reflowable EPUBs. This one assumes older
eyes, scanned pages and books in any direction. More background: [docs/CONTEXT.md](docs/CONTEXT.md).

## What it does

- **Big, calm controls**; an always-visible Menu button. App screens in **English by default**, or Urdu (mirrored) or both.
- **Right-to-left by default**, per-book direction (one tap to flip). Swipe, Next/Previous, the slider,
  thumbnails and the zoomed start corner all follow the book's direction.
- **Read Internet Archive books** page by page (no 200 MB download needed), or **save for offline**.
- **Your own PDFs**: pick a folder or files once.
- **Full-screen reading**: pinch, double-tap, `+ / − / Fit`, drag; zoom is kept when turning pages and
  sharp text is re-rendered when zoomed.
- **Go to page** (accepts ٠-٩ and ۰-۹ digits), page slider with ± steps, page thumbnails.
- **Named bookmarks** ("Surah Yasin"), resume where you left off, Undo on remove.
- **Polite to archive.org**: one shared rate limit (1 req/s, burst 3), Retry-After, jittered backoff,
  circuit breaker, and a disk cache.
- **Private**: no account, ads, analytics or backup. Only archive.org is contacted.

## Build

Requirements: JDK 17, Android SDK (platform 34). No third-party runtime libraries.

```bash
./gradlew testDebugUnitTest   # 75 unit tests (JVM, no device needed)
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

End-to-end tests drive the real app over adb (emulator or a USB-connected phone):

```bash
python3 tools/rtl_ltr_e2e.py                           # RTL/LTR matrix on emulator-5554
OBR_SERIAL=<serial from adb devices> python3 tools/rtl_ltr_e2e.py   # same on a phone
```

## Tested

| What | Result |
| --- | --- |
| Unit tests (JVM) | 75/75 pass |
| RTL/LTR matrix on a real phone (Galaxy Z Fold, Android 17) | 40/40 pass |
| Large PDFs on the phone (25–196 MB, up to 3,000 pages) | 5/5 pass, pages in < 90 ms (p95), no crashes |
| Mutation check | 17/17 injected bugs caught |

Not tested yet: real elderly readers, a budget phone, TalkBack and large fonts. Details and the honest
gap list: [docs/TESTING.md](docs/TESTING.md).

## Install

Download the APK from [Releases](https://github.com/procoder-net/open-book-reader/releases) and open it
on your phone (allow "install unknown apps" when asked). Android 7.0 or newer.

## Documentation

| Doc | What |
| --- | --- |
| [CLAUDE.md](CLAUDE.md) | One-page context for developers and AI assistants: decisions, commands, conventions |
| [docs/CONTEXT.md](docs/CONTEXT.md) | Why the app exists, who it is for, scope, IA etiquette, privacy |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Modules, ports, data model, key flows, state machines, security |
| [docs/TESTING.md](docs/TESTING.md) | What is tested, results, how to reproduce, and what is **not** tested yet |
| [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md) | All 75 requirements with implementation status |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Decision log |
| [docs/DESIGN.md](docs/DESIGN.md) | Visual language and elderly-first UX rules |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Phases, gates, owner to-do |
| [CHANGELOG.md](CHANGELOG.md) | Versions |

## Project layout

| Path | What |
| --- | --- |
| `app/src/main/java/org/openbookreader/core` | Pure-Java logic (direction, page-turn rule, IA client/parsers, rate limiter, cache, library) — unit-tested on the JVM |
| `app/src/main/java/org/openbookreader/ui` | Android screens (framework Views, no AndroidX) |
| `app/src/test` | Unit tests + recorded archive.org fixtures |
| `app/src/main/assets/shelves.json` | Featured shelves (edit to add your own) |
| `docs/` | Spec summary, scenario matrix (`scenarios.csv`) |
| `tools/` | Scenario generator, emulator E2E scripts |

## Adding a book source

The reader only talks to the `PageSource` port (`count()`, `render(index, width)`). To add a library
(Gutenberg, your own server), implement a `PageSource` plus a search parser, and add it to the book sheet.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Translations are especially welcome.

## Licence

Apache-2.0 — see [LICENSE](LICENSE) and [NOTICE](NOTICE). Privacy: [PRIVACY.md](PRIVACY.md).
