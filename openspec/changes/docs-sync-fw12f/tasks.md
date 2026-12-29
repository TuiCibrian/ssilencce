# docs-sync-fw12f tasks

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`, both fw12f feature
      `DOCS_DELTA.md`/`QA_REPORT.md` and the maintained docs.
- [x] Inspect integrated source for both fixes and reconcile claimed behavior against code
      (crop URI grant/decode/error paths and off-main allocation; video auto-hide rules,
      holds, fade timing, reading/karaoke/navigation typography, blur/vignette and unchanged
      non-video/In-cover paths).
- [x] Update `docs/FEATURES.md` (song-video auto-hide/lyrics restyle; shared crop editor).
- [x] Update `docs/CODE_MAP.md` (new fw12f section + amended entries).
- [x] Update `AGENTS.md` (condensed Repository Code Map).
- [x] Update existing `docs/architecture/ADR-080-...md`, `ADR-087-...md` and
      `docs/agents/domain.md` notes; no new ADR, ADR count remains 89.
- [x] Correct stale fw12e compact-three-line/~4 s lyric-expand wording only for fullscreen
      video while keeping non-video/In-cover lyrics accuracy.
- [x] Do not claim physical POCO validation or universal picker reproduction not proven;
      record inherited emulator evidence and limits honestly.
- [x] Self-review diff (only docs + this openspec change); no source/config/version/test/
      README/metadata/contributor/non-English-string edits; no device/emulator; no rebuild
      run in this docs-only role (parent runs full5gate).
- [x] Write `DOCS_DELTA.md` and `STATUS`.
