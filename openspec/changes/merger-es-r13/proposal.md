# merger-es-r13 — merge Spanish neutral overlay + queue block-drag + NP video seek

## Why

Run 13 produced independent patches that touch shared UI/resources on top of the integrated
queue-block-drag fix (parent tree `30e5a39780b92c1b4bcf65105eeaa66c196701cf`):

- `es-merge-r13` (filtered result `4e3cc37da7b3ef9ba8cbcfeeb5564b0f5a17dcfc`, base tree
  `5568bc0f3a45fb809ae42d788ddf4e93981b861c`): merged neutral Spanish `values-es/strings.xml`,
  deleted the four `strings_part*.xml` files, added the third Spanish picker entry and fixed
  11 hardcoded-English UI strings.
- `np-video-seek-r13` (coordinator-supplied completed patch): seekable thin progress bar in
  the hidden video bar and lyrics Navigation, legacy chrome pointer hold, seek sheet-drag lock.

The combination must preserve both the stable queue-level block-drag implementation and the
Spanish/localization changes, then pass resource validation and the three-flavor compile gate.

## What Changes

- Apply `patches/es-merge-r13.patch` with `git apply --3way` on the seeded parent tree and
  keep queue block-drag code untouched.
- Preserve all Spanish translations, the deletion of the four temporary part XMLs, the 11
  hardcoded-English fixes, language picker entries and byte-identical regional Spanish files.
- Run `openspec/changes/es-merge-r13/validate.py` and require `RESULT: OK`.
- Apply the completed `patches/np-video-seek-r13.patch`, resolve overlaps preserving both
  sides, add any Spanish text for new English keys to `values-es` only and update coverage
  validation if needed.
- Run serial single-slot compile gates for Github, Fdroid and Playstore DEBUG Kotlin once
  builds are released and both patches are merged.
- Record merge notes in `DOCS_DELTA.md` and results in `MERGE_REPORT.md`; no feature,
  refactor, dependency, schema, version or test changes.
