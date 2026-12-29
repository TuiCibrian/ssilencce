# es-4-r13: Neutral Spanish part 4 (`missing-03.txt`)

## Why
The regional Spanish translations (`values-es-rES`, `values-es-rUS`) do not cover every
string. Run 13 introduces one neutral Spanish resource folder, `values-es`, assembled from
parts. This worker owns the fourth part, listed in `missing-03.txt`.

## What Changes
- Add `app/src/main/res/values-es/strings_part4.xml` with the Spanish translations for the
  612 names in `missing-03.txt` (615 lines including plural items): 587 strings and
  3 plurals with `one`, `many` and `other` items.
- Leave `values-es-rES` and `values-es-rUS` byte-identical; touch no other locale.
- List strings that are identical in Spanish/English (brand names, acronyms, format names,
  placeholder-only patterns) as SKIPPED in the validation report and keep them out of
  `values-es`, per the brief.
