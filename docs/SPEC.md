# Open Book Reader — spec summary

The full living spec (business case, requirement tree, critic rounds, evals, MVP plan) is maintained as a
document by the project owner. This file summarises what the code is tested against.

- **Requirements:** 75 leaves (60 P0) across Library (F1), Internet Archive (F2), Reader (F3),
  Progress & bookmarks (F4), Reading direction RTL/LTR (F5), Search (F6), First run & help (F7),
  cross-cutting X1–X15, rights gate L1, integrations I0–I6.
- **Owner decisions:** books default to right-to-left; the app UI defaults to English (Urdu or both in Settings).
- **Combinatorial coverage:** `scenarios.csv` — 30 scenarios covering 395/395 valid value pairs of 10
  dimensions plus 6 risk triples (`tools/gen_scenarios.py`, seed 7).
- **Evals:** 75 JVM unit tests (`app/src/test`), 36-check RTL/LTR emulator matrix (`tools/rtl_ltr_e2e.py`),
  stress run over large/hostile PDFs (`tools/stress_e2e.py`, `tools/make_stress_pdfs.py`).
- **Mutation check:** 17/17 deliberately injected bugs caught by the unit tests.

For detail see `REQUIREMENTS.md` (status of every requirement), `TESTING.md` (results and gaps),
`ARCHITECTURE.md`, `DECISIONS.md`, `DESIGN.md`, `ROADMAP.md` and `CONTEXT.md` in this folder.
