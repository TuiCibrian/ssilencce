# es-3-r13 — Neutral Spanish part 3

## Why

The regional Spanish resources (`values-es-rES` and `values-es-rUS`) are missing a large set of
strings added in runs 5–12 (downloads, tags, song notes, sleep timer, lock screen, song videos, AI
lyrics, accent color, sorting, ghost mode, etc.). A new neutral `values-es` layer fills those gaps
for both Spain and Latin America without touching either regional file.

## What Changes

- Add `app/src/main/res/values-es/strings_part3.xml` with neutral Spanish translations for the
  names in `refs/es-r13/missing-02.txt` (602 lines = 601 resource names: 588 translated resources
  including the `sleep_timer_songs_remaining` plural with `one`/`many`/`other`, and 13 entries
  skipped because they are identical in both languages or format-only).
- Follow the shared Spanish style contract: "tú" form, sentence case, opening `¿`/`¡`, fixed
  terminology, source punctuation parity, placeholders/escapes preserved.
- Do not modify `values-es-rES`, `values-es-rUS`, any other locale, or the base English resources.
