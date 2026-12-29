# es-2-r13

## Why

The regional Spanish files (`values-es-rES`, `values-es-rUS`) do not cover all English strings.
Run 13 adds one neutral Spanish layer in a new `app/src/main/res/values-es/` holding only the
missing names. This worker owns part 2: every line of `missing-01.txt` (680 lines, 673 unique
names), written to `app/src/main/res/values-es/strings_part2.xml`. The regional files stay
byte-identical.

## What Changes

- New `app/src/main/res/values-es/strings_part2.xml` with 644 translated entries (637 strings and
  7 plurals with `one`, `many` and `other`), neutral Spanish in `tú` form, following the fixed
  glossary of the run-13 contract.
- 29 list names are listed as SKIPPED in `REPORT.md` and not written to `values-es`: their text is
  identical in both languages (symbols, ratios, format-only strings, and words such as GIF,
  Karaoke, Audio, Instrumental, Experimental). They fall back to the default resources.
- No Kotlin source, dependencies, version, Room schema, tests, or regional `values-es-rES` /
  `values-es-rUS` files are changed.
