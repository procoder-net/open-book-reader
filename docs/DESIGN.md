# Design: visual language and UX rules

## Concept: a hand-bound book

Teal-green binding, gold leaf and vellum paper, with the scanned page as the hero. Boldness is spent in
one place, the gilt double rule under every header; everything else stays quiet.

| Token | Hex | Use |
| --- | --- | --- |
| Binding | `#0F4C45` | Headers, primary buttons, selected chips |
| Binding dark / glass | `#0A3631`, `#E60A3631` | Snackbars, reader toolbar (see-through) |
| Gilt | `#B8862B` | Header rule, Next/Previous, progress lines, accents |
| Gilt light | `#EAD9A8` | Text and icons on dark surfaces |
| Vellum | `#F6F2E4` | App background, secondary buttons, sheets |
| Ink | `#1B1F1D` | Body text |
| Muted | `#5E625C` | Secondary text |
| Rule | `#DDD6BE` | Progress track, outlines |
| Madder | `#9E2A2B` | Delete / remove only |

Type: system serif (bold) for book titles and headers, to evoke print; system sans for everything else.
"Larger text and buttons" multiplies all sizes by 1.2.

## Components

- **Header**: binding fill, title in serif, gilt double rule (3 dp + 1 dp) at the bottom.
- **Book row**: white card (20 dp radius, 2 dp elevation), first-page cover (58×80 dp), serif title,
  source + direction line, gilt progress line, page label, ⋮ menu.
- **Continue-reading hero**: the one large element on Home; cover 92×128 dp, title, progress.
- **Buttons**: primary (binding), accent (gilt with ink text), secondary (vellum with binding outline).
  Minimum 64 dp tall. Labels are bilingual when the app language is "both".
- **Sheet** (`ui/Sheet.java`): the only menu/dialog component. Rounded top (28 dp), gilt handle, rows of
  68 dp with an icon disc and label, ✓ for the current choice, red for destructive actions. Variants: menu,
  confirm, input (page number / bookmark name), waiting.
- **Reader**: page full screen; see-through dark toolbar top and bottom; gilt Next/Previous; outline
  buttons for Go to page, Bookmark, List, Pages, More; round `+ − Fit` zoom buttons; always-visible Menu
  button; small page chip when the menu is hidden.

## UX rules (elderly-first)

1. Every action reachable in ≤ 3 taps from where the reader is (budgets: continue 1, go to page 3,
   bookmark 3, open bookmark 3, flip direction 3).
2. Touch targets ≥ 48 dp; main actions ≥ 64 dp.
3. The menu can never be lost: a Menu button is always on screen in the reader.
4. Every error says what happened and what to do ("No internet. This page isn't saved yet — Tap to retry").
5. Destructive actions confirm, and removal offers 10 s Undo.
6. Reader controls use absolute left/right from the book's direction; RTL books put Next on the left.
7. Settings are few and plainly explained; defaults work without touching them.
8. Bilingual text: Urdu first line, English second line (78% size) in "both" mode; one language otherwise.

## Screens

See `docs/screenshots/`: library (English), reader with an LTR book, reader with an RTL Urdu book, book
menu sheet, search shelves, locked and damaged PDF messages, and the first prototype for comparison.
Some screenshots were taken before English became the default and show bilingual labels.
