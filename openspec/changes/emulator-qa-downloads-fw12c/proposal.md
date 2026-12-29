# emulator-qa-downloads-fw12c — RUN12 fw12c QA chunk 5 (downloads, translation language/favorites)

## Why

Final QA on the subdirector-supplied `_integration12` build (Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`)
before release: verify the fw12c fixes for YouTube link metadata review (youtu.be with leading `_`, watch
with `list`/`start_radio`), Cancel/Back landing, failed/cancelled queue rows, and the per-song translation
language + favorite-language persistence from `lyrics-lang-fw12c`.

## What Changes

- QA-only, no source fixes. Fresh silent session on `ssilencce-mcp` with the supplied github DebugApk
  (`36787BD4AFEF303557A33351C1465787E757AB7EE4F67BF3FCC93488C18CDE8A`).
- Five cases: (1) youtu.be share URL with leading-underscore id resolves metadata; (2) watch URL with
  `list`/`start_radio` resolves metadata; (3) Cancel/Back returns to Downloads home and relaunch/reopen stays
  there; (4) safe unrelated failed/cancelled job shows short reason/Copy details/Retry instead of downloading;
  (5) per-song translation language persists while switching two fixture songs and favorite-language
  picker/settings persist. Protected ids `___5em4BNjg` / `H5eOMgssfbU` are never enqueued or downloaded.
- Evidence under `runtime/verify/results/run12-fw12c/downloads/`; report under `openspec/changes/emulator-qa-downloads-fw12c/`.
- Pre-mutation baseline captured while app was stopped and restored byte-for-byte at the end.
