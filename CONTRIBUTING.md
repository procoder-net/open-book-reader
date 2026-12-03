# Contributing

Thanks for helping! Ground rules:

1. **Elderly-first.** Every new control needs a 48 dp+ touch target, a bilingual label, and a plain error
   message that says how to fix it. Prefer fewer settings.
2. **Both directions.** Anything that moves through pages must follow `book.rtl` and use absolute
   left/right (never layout start/end) in the reader.
3. **Be polite to archive.org.** All requests go through `RateLimiter`; never add parallel fetch loops.
4. **No new runtime dependencies** without discussion (APK size, F-Droid).
5. **Tests.** Logic lives in `core/` with a JVM test. Run `./gradlew testDebugUnitTest` before a PR.
6. **No book content in the repo.** Fixtures are metadata only; no file over 1 MB.

Add `// SPDX-License-Identifier: Apache-2.0` to new source files.
