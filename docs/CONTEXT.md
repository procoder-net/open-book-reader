# Context: why Open Book Reader exists and who it is for

## Origin

On 2026-11-30 the project owner wanted a simple way for elderly family members to read an old scanned
Urdu tafseer (Tafseer Jawahir ul Quran: introduction + volumes 1–3, four scanned PDFs, 565 MB, about 1,480
pages). Generic PDF apps were hard for them: small controls, pages turning the wrong way for an Urdu book,
zoom resetting on every page, and losing their place.

A first prototype ("Tafseer Reader") was built and tested on an emulator the same day: big buttons,
right-to-left page turning, go-to-page, bookmarks, resume. On 2026-12-03 the owner asked to turn it into
a general reader for Internet Archive books and any PDF, to open-source it, and to build it from a full
spec with evals. The spec was produced with an Architect / Critic / Researcher process (two independent
critic panels raised 26 issues, all resolved into requirements) and the app was rebuilt, redesigned and
tested.

## Problem

Older readers of scanned books cannot comfortably find a page, read it at a legible size, or pick up where
they left off on a phone. Today's readers assume young eyes, left-to-right books and reflowable EPUBs.

| Pain | Evidence |
| --- | --- |
| Scanned Urdu text too small; zoom unreliable | Rekhta App Store reviews (India store) report tiny Urdu text and zoom not working |
| Archive books hard to read on mobile; apps need constant internet | Open Library Reader listing; rated 3.0/5 from 46 ratings |
| Whole-book PDFs are huge to copy and store | Each Tafseer volume is 164–196 MB |
| Pages turn the wrong way for Urdu/Arabic | Most PDF readers default to LTR; eKitaab advertises RTL as a feature |
| Losing your place, fiddly gestures | Owner feedback for elderly family members |

Review counts are small; treat them as signals, not proof. Customer problems are **not yet validated**
with real users (see Roadmap: usability study).

## Who it is for

| Persona | Needs |
| --- | --- |
| Elderly RTL reader (65+, presbyopia, low tech skill) | Continue reading in one tap, big text, go to a page, bookmark, never get lost |
| Family helper | Install once, add books, save for offline, help remotely ("Get help" shares a diagnostic text) |
| Student / scholar | Search Internet Archive, many bookmarks, compare editions |
| Low-bandwidth reader | Read page by page with little data; offline copies |
| Contributor | Small, dependency-free code; clear tests; easy to add a book source |

## What it does (v0.2.0)

- **Library**: continue-reading card, books with covers and a reading-progress line, add PDFs by folder or
  file, remove with 10-second Undo.
- **Internet Archive**: search with language chips (All, Urdu, Arabic, English, Hindi, Persian), featured
  shelves (no typing), automatic retry with all languages when a search finds nothing, a book sheet
  (Read now / Save for offline / Add to my books / View on archive.org), page streaming with a disk cache,
  offline download verified as a real PDF, and a rights gate that hides restricted, lending, dark or
  removed items.
- **Reader**: full screen, always-visible Menu button, pinch / double-tap / `+ − Fit` zoom, zoom kept
  across page turns with each page starting at the top-right (RTL) or top-left (LTR), sharp re-render when
  zoomed, back-gesture protection on the edges, Go to page (accepts ٠-٩ and ۰-۹), slider with ‹ › steps,
  page thumbnails, night colours, volume keys turn pages, screen-on released after 10 minutes, "Normal view"
  reset, "Get help" share.
- **Bookmarks**: named bookmarks ("Surah Yasin"), list across all books.
- **Directions**: per-book RTL/LTR, RTL by default; all controls follow it.
- **Languages**: app UI in English (default), Urdu (mirrored) or both.
- **Settings**: app language, book reading direction default, larger text and buttons, night colours,
  volume keys, Wi-Fi-only downloads, saved pages (size + clear), privacy & about.

## What it deliberately does not do (v1 non-goals)

EPUB/DjVu/CBZ, OCR text reflow, text-to-speech, borrowing in-copyright lending-library books, accounts,
cloud sync, uploading to the Internet Archive.

## Internet Archive etiquette

The app is a polite client: one shared rate limit for all archive.org requests (1 per second, burst 3),
honours `Retry-After` (capped at 300 s), full-jitter backoff, a 10-minute pause after 3 consecutive
403/429 responses, fetches pages only on slider release, small (≈200 px) cover and thumbnail images, and a
`User-Agent` with the app version. Before any store listing the owner should email info@archive.org about
the client (decision DL-04, open). The app is independent and not affiliated with the Internet Archive.

## Privacy and legal

- No account, ads, analytics or crash reporting; Android backup disabled; HTTPS only; archive.org hosts only.
- Book content is never in the repository; fixtures are metadata only.
- Items the Archive restricts or removes are not shown, and their cached pages are purged.
- Licence: Apache-2.0 (owner did not choose; Apache-2.0 kept as the proposed default).

## Glossary

- **RTL / LTR** — right-to-left / left-to-right reading direction of a book (page order), or of the app's layout.
- **IA** — Internet Archive (archive.org).
- **IIIF** — the image standard IA uses; its manifest gives the page count.
- **Rights gate (L1)** — the check that blocks restricted / lending / dark / removed items.
- **Sheet** — the app's single bottom-sheet component for menus, confirmations and small forms.
