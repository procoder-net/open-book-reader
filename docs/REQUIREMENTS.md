# Requirements and implementation status

75 requirements (60 P0): 61 from the initial spec + 14 added after two independent critic panels.
Tags: [S] stated by the owner · [I] inferred · [R] researched · [A] assumed.
Status: ✅ built and tested · 🟡 built, not automatically tested / partial · ⬜ not built.

## F1 Library
| ID | Requirement (acceptance) | Pri | Tag | Status |
| --- | --- | --- | --- | --- |
| F1.1 | Continue-reading card opens the last book at its last page in 1 tap | P0 | S | ✅ |
| F1.2 | Books listed newest-opened first, with source, direction, progress | P0 | S | ✅ |
| F1.3 | Empty library shows two big actions (Find books online / Add my PDFs) | P0 | I | ✅ |
| F1.4 | Add PDFs by folder (depth 2) or files; read grant survives reboot | P0 | S | ✅ (manual) |
| F1.5 | Remove via ⋮ menu with confirm + 10 s Undo restoring progress and bookmarks; never deletes the user's PDF | P0 | I | ✅ |
| F1.6 | Moved file shows "This file was moved. Find it again", no crash | P0 | I | 🟡 |
| F1.7 | Smooth with 500 books | P1 | A | ⬜ (ScrollView; virtualise beyond 50) |
| F1.8 | Friendly names for local files | P2 | S | ✅ (underscores → spaces) |

## F2 Internet Archive books
| ID | Requirement | Pri | Tag | Status |
| --- | --- | --- | --- | --- |
| F2.1 | Open an IA book from a search hit (manifest + metadata) | P0 | S | ✅ (manual) |
| F2.2 | Page count from the IIIF manifest | P0 | R | ✅ |
| F2.3 | Stream page images sized to the screen, polite fetching | P0 | R | ✅ |
| F2.4 | Save for offline: PDF by format priority, size + % of free space shown, Wi-Fi-only default, verified on completion | P0 | S | 🟡 (one real download done; verification unit-untested) |
| F2.5 | Disk cache; re-reading a page makes 0 network calls | P0 | I | ✅ |
| F2.6 | Offline: cached pages show; uncached page explains + Retry | P0 | I | ✅ (unit) |
| F2.7 | Downloaded copy used on next open, position kept | P0 | I | 🟡 |
| F2.8 | Item without page images → offer download or explain | P0 | R | 🟡 |
| F2.9 | Cancel / delete a download | P1 | I | 🟡 |

## F3 Reader
| ID | Requirement | Pri | Tag | Status |
| --- | --- | --- | --- | --- |
| F3.1 | Full screen incl. notch area; bars return on edge swipe | P0 | S | ✅ (manual) |
| F3.2 | Tap toggles menu; always-visible Menu button; hint on first 5 hides | P0 | S | ✅ |
| F3.3 | Pinch, double-tap, `+ − Fit` zoom (1–5×) | P0 | S | 🟡 (buttons + drag tested; pinch/double-tap not automatable on emulator) |
| F3.4 | Page turn follows book direction | P0 | S | ✅ (unit + E2E) |
| F3.5 | Big Previous/Next buttons; volume-down = next | P0 | S | ✅ |
| F3.6 | Zoom kept on turn; new page starts top-right (RTL) / top-left (LTR); swipe turns only from that edge | P0 | S | ✅ |
| F3.7 | Sharp re-render when zoomed (≤ 2,800 px), stale renders dropped | P0 | I | ✅ |
| F3.8 | Go to page 1–N; Western, Urdu and Arabic digits | P0 | S | ✅ |
| F3.9 | Slider (fetches on release) with ‹ › steps; mirrors book direction | P0 | S | ✅ (manual) |
| F3.10 | Thumbnail grid, ≥ 120 dp, ≤ 3 columns on phones, order follows direction | P0 | S | ✅ (stress) |
| F3.11 | Night colours | P1 | I | ✅ |
| F3.12 | Screen on while reading, released after 10 min idle | P1 | I | 🟡 |
| F3.13 | Back-gesture exclusion on the reader's side edges | P0 | I | 🟡 |
| F3.14 | Printed page labels / per-book page offset | P1 | I | ⬜ |

## F4 Progress and bookmarks
| ID | Requirement | Pri | Tag | Status |
| --- | --- | --- | --- | --- |
| F4.1 | Resume last page per book after app kill / reboot | P0 | S | ✅ |
| F4.2 | Named bookmark (≤ 60 chars, optional), replace on same page | P0 | S | ✅ |
| F4.3 | Bookmarks list across books; open; delete with confirm | P0 | S | ✅ |
| F4.4 | Export / import library + bookmarks (JSON v1, ≤ 5 MB) | P1 | I | ⬜ |

## F5 Reading direction (RTL and LTR)
| ID | Requirement | Pri | Tag | Status |
| --- | --- | --- | --- | --- |
| F5.1 | Every book stores `rtl` | P0 | S | ✅ |
| F5.2 | Default: RTL; named LTR language → LTR; RTL language or `rl` → RTL (owner rule) | P0 | S | ✅ |
| F5.3 | One-tap flip (reader More / library ⋮) with Undo; shows current state | P0 | S | ✅ |
| F5.4 | Swipe, arrows, slider, start corner, thumbnails, volume keys follow `rtl`; absolute left/right | P0 | S | ✅ (E2E 36/36) |
| F5.5 | App chrome direction independent of book direction | P0 | S | ✅ (E2E Urdu UI) |

## F6 Search Internet Archive
| ID | Requirement | Pri | Tag | Status |
| --- | --- | --- | --- | --- |
| F6.1 | Search box + big Search button; ≥ 2 chars; 30 results per page | P0 | S | ✅ (manual) |
| F6.2 | Language chips (All, Urdu, Arabic, English, Hindi, Persian) | P0 | I | ✅ |
| F6.3 | Result card with cover; book sheet (Read now / Save offline / Add / View on archive.org) | P0 | I | ✅ (manual) |
| F6.4 | Urdu/Arabic script queries encoded | P0 | A | ✅ |
| F6.5 | Empty / error states with next step | P0 | I | 🟡 |
| F6.6 | Exclude restricted and lending items | P0 | R | ✅ |
| F6.7 | Load more results | P1 | I | 🟡 |
| F6.8 | Featured shelves from `shelves.json` (0 typing) | P0 | I | ✅ |
| F6.9 | Zero-hit fallback to All languages, with notice | P0 | I | 🟡 |

## F7 First run and help
| ID | Requirement | Pri | Tag | Status |
| --- | --- | --- | --- | --- |
| F7.1 | Welcome with two big actions | P0 | S | ✅ |
| F7.2 | In-reader help screen with gesture pictures | P1 | I | ⬜ (tips in About) |
| F7.3 | First-run preset picker (large print / standard) | P1 | I | 🟡 (Settings: larger text) |
| F7.4 | "Get help" shares a ≤ 600-char diagnostic text | P1 | I | ✅ (manual) |
| F7.5 | "Normal view" resets zoom, night, controls | P1 | I | ✅ (manual) |

## Cross-cutting, rights and integrations
| ID | Requirement | Pri | Tag | Status |
| --- | --- | --- | --- | --- |
| X1 | Content descriptions; targets ≥ 48 dp (main ≥ 64 dp); text scales to 200% without clipping | P0 | R | 🟡 (no font-scale tests) |
| X2 | No analytics/ads/accounts/backup; only archive.org contacted; privacy note | P0 | S | ✅ |
| X3 | Every message available in Urdu and English | P0 | S | ✅ |
| X4 | Strings as Android resources for translators | P1 | I | ⬜ |
| X5 | Shared rate limit, Retry-After, jitter, circuit, User-Agent, timeouts | P0 | I | ✅ |
| X6 | APK ≤ 150 KB, no third-party libraries | P1 | A | 🟡 (debug 175 KB) |
| X7 | Apache-2.0, NOTICE, README, CI, not-affiliated notice, no book content | P0 | S | ✅ |
| X8 | Hostile PDFs: locked/damaged messages, bitmap caps, failing book not auto-opened; isolated renderer + fuzz (P1) | P0 | I | 🟡 (no isolation/fuzz) |
| X9 | Memory budget by bytes; bounds-checked decode; trim on low memory | P0 | I | ✅ (stress) |
| X10 | Safe identifiers and file paths | P0 | I | ✅ |
| X11 | Only the launcher exported (CI check) | P1 | I | ✅ |
| X12 | Sanitised metadata (string-or-array, control/bidi stripped, caps) | P0 | I | ✅ |
| X13 | App language setting: English (default) / Urdu (mirrored) / both | P0 | S | 🟡 (manual) |
| X14 | TalkBack: page announces "Page n of N"; controls labelled | P0 | I | 🟡 (labels done; no journeys) |
| X15 | Contrast ≥ 7:1 primary, ≥ 4.5:1 elsewhere | P0 | I | ⬜ (not measured) |
| L1 | Rights gate on open (≤ 1/day): restricted/lending/dark/gone/451 → hidden, cache purged | P0 | R | ✅ |
| I0 | `PageSource` port (PDF, IA stream, fakes) | P0 | I | ✅ |
| I1–I5 | IA search, metadata, IIIF/pages, download; Storage Access Framework | P0 | R | ✅ (contract tests on fixtures) |
| I6 | Library export file schema v1 | P1 | I | ⬜ |
