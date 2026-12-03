# Roadmap

| Phase | What | Exit gate | Status |
| --- | --- | --- | --- |
| 0. Data and access | Record archive.org fixtures, sample 40 Urdu items, scenario matrix | Fixtures + `scenarios.csv` | Done |
| 1. Core logic | Direction, page turn, IA client, rate limiter, cache, library | 75 unit tests, mutation ≥ 90% | Done (17/17) |
| 2. Reader + library UI | Full-screen reader, sheets, settings, redesign, languages | RTL/LTR matrix 100%, stress pass | Done |
| 3. **Usability study** | 5 readers aged 60+ (2 Urdu, 1 Arabic, 2 English) | ≥ 4/5 find a book in ≤ 3 tries; J1–J6 within tap budgets | **Next** |
| 4. Hardening | Isolated PDF renderer + fuzzing (X8); font-scale, contrast, TalkBack tests (X1, X14, X15); export/import (F4.4); strings to resources (X4); printed page labels (F3.14); low-end device run (G4) | All P0 evals incl. accessibility | Planned |
| 5. Release | Owner picks repo + licence; email IA (DL-04); signed release build; GitHub Releases → F-Droid → Play | Privacy policy URL, release APK ≤ 150 KB, store listing with not-affiliated notice | Planned |

**Go / no-go before stores.** If page loads exceed 4 s p95 on 4G (A1), or the Internet Archive asks the app
to slow down (A3), stores wait and "Save for offline" becomes the default way to read.

## Owner to-do

- [ ] Create an empty GitHub repo (personal or organisation) and share its name, so the code can be pushed.
- [ ] Confirm the licence (Apache-2.0 proposed) or choose GPL-3.0 / MIT.
- [ ] Email info@archive.org describing the app and its request limits.
- [ ] Arrange 5 short sessions with elderly readers (family members are ideal).
- [ ] Try the APK on a real, ideally budget, Android phone.

## Ideas after v1

More sources behind the `PageSource` port (Project Gutenberg page scans, a family's own server);
two-page spreads on tablets; text-to-speech for books with OCR text; sharing a bookmark with family;
per-book page offset learned from the printed table of contents.
