# es-1-r13 — Neutral Spanish part 1 (`values-es/strings_part1.xml`)

## Why
The new neutral Spanish `values-es/` overlay must cover the strings missing from the regional
`values-es-rES` and `values-es-rUS` files so Spanish users on any dialect get translated UI.

## What Changes
- Add `app/src/main/res/values-es/strings_part1.xml` with neutral Spanish translations for every
  entry in `refs/es-r13/missing-00.txt` that needs translation (general actions, ghost search,
  notification settings, playlist import, batch tag editor, custom tags, ReplayGain scan, song
  videos, audio cutter, battery guide arrays and language names).
- Skip `*_values` arrays, @string-reference-only/number arrays, technical language codes and
  strings identical in both languages, listing each in `REPORT.md`.
- Leave `values-es-rES` and `values-es-rUS` byte-identical.
