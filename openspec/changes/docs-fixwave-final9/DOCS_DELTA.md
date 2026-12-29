# DOCS_DELTA — docs-fixwave-final9 (applied)

Status: applied and compile-gate green. Documentation, QA-plan wording and export-metadata
reconciliation only. No app/device/emulator work and no runtime PASS is claimed.

## Applied fixer deltas

- **fixer-queue-scroll9** — `docs/CODE_MAP.md` `QueueScreen.kt` Notes now describes the pending
  restore: the first visible index/offset is kept when the query becomes blank and `scrollToItem`
  runs only after the unfiltered item count is laid out, so a short filtered list cannot clamp the
  restore to the top; the saved origin and pending restore drop on a shown-queue identity change.
- **fixer-queue-reorder9** — no maintained-doc change: the existing queue-screen/reordering entries
  already cover the persisted shown-queue drag behavior. No edit.
- **fixer-translate9b** — `docs/FEATURES.md` automatic-translation bullet, the
  `WholeSongLyricsTranslator.kt` Responsibilities entry in `docs/CODE_MAP.md`, and both the
  Tech-Stack and `data/local/` snippets in `AGENTS.md` now describe the numeric marker plus
  sentence terminator, lenient square-bracket handling and the one-duplicated-segment repair with
  a one-slot order limit; the per-chunk plain fallback and flavor split are unchanged.
- **fixer-list-scroll9** — `docs/CODE_MAP.md` `QuickSearchScrollMemory.kt` now records the origin
  as the first visible adapter position plus the decorated top offset measured from the padded
  content start (`scrollToPositionWithOffset` space), so the reserved Aurora header padding is not
  added twice.
- **fixer-fgs-triage9** — `docs/CODE_MAP.md` `PlaybackService.kt` Notes and the `AGENTS.md`
  playback code-map bullet now include the media-button foreground-start handshake: a deferred
  secret placeholder satisfies `startForegroundService`, the visible-UI gate still withholds the
  real notification, and the normal activity-stop path posts/promotes it.

No new ADR. `docs/agents/domain.md` and `docs/MISSING_FEATURES.md` need no change for these
bug/stability fixes. No QueueBrowse/ADR-082 wording was changed.

## QA plan corrections

- `runtime/verify/results/run9/fix-plan/QA_COMMON.md` and `QA_FIX_2.md` now relaunch
  `com.ssilencce.debug/com.ssilencce.activities.MainActivity`, the package-manager-resolved
  exported alias; the concrete `.ui.screen.MainActivity` is not exported.
- `QA_COMMON.md` and the `QA_FIX_2.md` setup now require a full-width docked Gboard/IME, not a
  zero-height/floating toolbar, and point to the existing emulator-only recovery in
  `runtime/verify/results/run9/fix-2/ime-a/notes.md`; app data is not cleared.
- Partial FIX-3 sessions now explicitly leave the AVD silent and running; only the final FIX-3
  session (after all assigned evidence) shuts it down. Case count, NO SOUND, AVD target and
  restrictions are unchanged.
- `openspec/changes/docs-sync9/USER_CHECKS_ON_POCO.md` keeps the three expected screenshot names
  unchecked and pending until produced. No failed QA/finding/history file was edited.

## Export metadata

- Existing `scripts/export-run9-fixwave.ps1` and
  `openspec/changes/docs-fixwave9/EXPORT_USAGE.md` were not changed (no churn).
- Integration index metadata: **0** tracked `.apk`/`.aab`/`.apks`/`.xapk` files and **0** such
  staged paths. `app/build` is ignored by `app/.gitignore`, and the helper diffs only the staged
  index, so no QA APK/AAB can enter either patch. No narrow exclusion was needed; existing
  exclusions, both baseline-relative alternatives and environment restore were left intact.
- `-ValidateOnly` output: `BASELINE_TREE=20194c73518841cce38066b061a0fc418dce27ab`,
  `CURRENT_TREE=ea97a83989f878aff6d0499ffc85dab513a444a9`,
  `VALIDATION=RECONSTRUCTED_ONLY`; staged diff contains 1495 files and 0 APK/AAB paths. No final
  patch was created; `_integration9`, the main repo and git history were not written.

## Runtime status

The queue/list scroll restores, translator marker repair and media-button handshake are pending
fresh QA retest. Existing failed findings and saved evidence remain history; no PASS is claimed.

## Verification

- `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL in 12s`, exit 0 (compile only).
- Focused diff review against `.orchestra/PATCH_BASE`: only `AGENTS.md`, `docs/CODE_MAP.md`,
  `docs/FEATURES.md`, the three fix-plan files, `USER_CHECKS_ON_POCO.md` and this change record.
  No version, test, README, metadata, contributor, integration or history change.
