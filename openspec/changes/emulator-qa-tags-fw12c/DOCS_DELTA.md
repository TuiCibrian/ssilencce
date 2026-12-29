# DOCS_DELTA — emulator-qa-tags-fw12c

QA-only chunk. No app source, resources, docs, ADRs or version files were modified.
Apply no canonical doc edits from this change; only this report/protocol set and the
untracked runtime evidence were added.

## Decisions

- **System media-write consent (Android 16):** Saving tags through MediaStore showed the
  system MediaProvider dialog "Allow ssilencce (Debug) to modify this audio file?" (single)
  and "... to modify 2 audio files?" (batch, and again on batch undo). The dialog was
  accepted with Allow; this is OS-enforced per-write user consent, not an app failure.
- **Fixture baseline backup:** Before destructive tag edits, both the host-side generated
  originals and the device copies pulled from `/sdcard/Music/QA/TagsFw12c` were kept under
  the QA evidence folder; SHA256/tag dumps were recorded for before/after comparisons.
- **Derived cache cleanup:** After exact baseline app-data extraction, the launch-created
  derived cache `files/datastore/playback_state_v1.json` (absent from the baseline capture)
  was removed so the restored `shared_prefs`/`databases`/`files` file set is identical to
  baseline. All baseline file hashes and the logical SQL dump match exactly.
- **MCP unicode readback artifact:** For the accented query `MÚNOU` (U+00DA), the MCP screen
  hierarchy text reported `MAsNOU`; the emulator screenshot shows the EditText contains
  `MÚNOU` and results include the fixture title U+7121 U+80FD. Treated as a tooling text
  readback artifact, not an app defect; evidence uses the screenshot for the field text.
- **Evidence filename case collision:** The first lowercase `munou` screenshot/state files
  and the later uppercase `MUNOU` files differed only by case and collided on the
  case-insensitive Windows filesystem (uppercase overwrote lowercase). Uppercase evidence
  was renamed to `case5-search-MUNOU.*`; a bounded fresh recheck re-pushed fixture 01 only,
  captured lowercase `munou` as `case5-recheck-lower-munou.*`, then removed the fixture,
  rescanned, restored the exact baseline tar again and stopped the emulator.

## Blocked / skipped items

- None. All five assigned cases executed on the leased emulator.
