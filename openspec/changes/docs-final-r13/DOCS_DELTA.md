# DOCS_DELTA — docs-final-r13

Docs-only follow-up pass. Applied only the archived follow-up reports
`fixer-restore-feedback-r13`, `es-qa-fix-r13` and `fixer-review-r13`. No source, resource,
Gradle, device, version, dependency, Room schema or test change.

## Maintained docs changed

### docs/CODE_MAP.md

- `util/BackupHelper.kt` (Responsibilities): "A successful settings import returns `true` to
  trigger Settings UI recreation." -> "A successful settings import marks the restore result
  for Settings UI recreation."
- `util/BackupHelper.kt` (Outputs): "`BackupCreationResult` with skipped-media list; legacy
  toast messages; restore summary." -> "`BackupCreationResult` with skipped-media list;
  `RestoreBackupResult` (feedback message resource plus requires-recreate flag) and restore
  summary."
- `util/BackupHelper.kt` main Notes: appended the Run 13 (`fixer-restore-feedback-r13`) note
  that `restoreBackup` no longer shows feedback itself and returns
  `RestoreBackupResult(messageRes, requiresRecreate)` for every outcome
  (success/partial/nothing/failure/no-space) so the Settings flow can defer the message across
  its activity recreate.
- `util/BackupHelper.kt` run-12/run-8 summary line: "returns recreation for settings/UI
  customization" -> returns a `RestoreBackupResult` requesting recreation for settings/UI
  customization.
- `util/BackupHelper.kt` artist-images restore note: replaced "`restoreBackup` returns true
  when artist images were restored so the Settings flow recreates the UI" with the
  `RestoreBackupResult` formulation (`messageRes` carries feedback; `requiresRecreate` true for
  settings, UI customization or artist images; feedback shown after recreate).
- `ui/screen/settings/PreferencesScreenFragment.kt` Notes: appended the Run 13 one-shot
  `PendingRestoreFeedback` flow (process-level holder, activity recreate, consume once on
  recreated `onResume` posted to the main looper so `AuroraFeedback` attaches; immediate
  feedback when no recreate; failure/partial/nothing/no-space and success survive recreate and
  do not replay on later rotations).
- `res/values/` Notes: appended the `fixer-restore-feedback-r13` string rewrite note
  (`could_not_restore_data`, `restore_failed_no_space`, `restore_nothing_restored`,
  `restore_partial_success`; matching neutral Spanish including new `could_not_restore_data`;
  regional files untouched).
- `res/values-es/strings.xml` entry: updated counts from 2150/2130 to **2151 resources / 2131
  strings** (verified with `validate.py` `RESULT: OK`; `could_not_restore_data` added by the
  restore-feedback fix), and appended notes for the `es-qa-fix-r13` 10 neutral-value rewrites,
  the About accessibility-label key reuse, the `fixer-review-r13` values-es escape/period
  corrections, and the restore-feedback Spanish additions/rewrites.
- `res/layout/` Notes: `preference_general_theme.xml` toggle buttons use 13 sp text and 4 dp
  horizontal padding so `Automático` fits in all Spanish locales at 1.3.
- `ui/theme/AuroraHeaderScroll.kt` Notes: appended `applyPinnedHeaderSpace()` returning whether
  top padding changed at the top, snapping to position 0 and posting one re-apply (Playlists
  shortcut header overlap fix).
- `ui/component/compose/container/AuroraModal.kt` … `AuroraRows.kt` entry: `AuroraChoiceRow`
  labels wrap up to two lines and optional summaries up to three lines; radio/checkbox rows
  grow only when needed.
- `ui/component/compose/aurora/AuroraHomeActions.kt`: updated Responsibilities to the compact
  tile metrics (8 dp horizontal padding/gap, 32 dp icon box, 13 sp label, replacing the stale
  38 dp icon-box note) and appended the word-boundary wrapping note (`Más reproducidas`).
- `ui/screen/sleeptimer/SleepTimerScreen.kt` Responsibilities: duration quick-preset chips use
  a `FlowRow` of content-sized `OutlinedButton`s (no single-line ellipsis) and `SwitchButton`
  titles wrap up to three lines.
- `ui/screen/about/AboutScreen.kt` Responsibilities: author-section GitHub/email icon buttons
  use `R.string.view_profile_on_github` / `R.string.write_an_email` accessibility labels (no
  hardcoded English).
- `ui/component/compose/profile/ProfileSettingsCard.kt` Responsibilities: summary allows two
  lines.
- `ui/screen/profile/ProfileScreen.kt` Responsibilities: `ProfileStatCell` values allow two
  centered lines with 4 dp cell padding and `FavoriteCard` labels allow two lines.
- `ui/screen/edits/ImageEditorScreen.kt` Responsibilities: top-bar title allows two lines and
  template labels allow two centered lines.
- Run 13 section: updated the `values-es` count to 2151/2131, added the
  "Run 13 follow-up fixes" subsection for `fixer-restore-feedback-r13` and `es-qa-fix-r13`,
  and extended Verification with the follow-up docs pass.

### docs/FEATURES.md

- Appended to the **Backup/restore** bullet: a restore that fails, is partial or runs out of
  space after data was already applied (including settings, UI customization or artist images
  requiring Settings recreation) still shows its result message once on the recreated Settings
  screen; failure/partial warns that part of the data may already be restored and the file may
  be damaged or incomplete; full success shows only the success message; later rotations do
  not repeat it.

## Docs checked and left unchanged (and why)

- `docs/MISSING_FEATURES.md`: no change. The existing backup/restore gap notes (50 MiB clips,
  free-space messages, 16 content types) remain accurate; the follow-up only improves result
  wording/delivery. `es-qa-fix-r13` added no feature/setting.
- `AGENTS.md`: no change, per all three follow-up DOCS_DELTAs ("No changes"); the condensed
  map already states the `values-es` neutral fallback layer. (Its inherited inline count
  predates the one-key addition; left untouched because the follow-up reports explicitly
  require no `AGENTS.md` edits.)
- `docs/agents/domain.md`: no change; no new ADR, ADR count remains 90.
- `docs/architecture/ADR-*.md`: no change. ADR-047 was re-read: live typed SharedPreferences
  import, Settings activity recreation after a successful settings import, and honest
  partial-result reporting remain the contract; deferring the result message across that
  recreate is an implementation detail of the existing contract, not a new architectural
  decision. ADR-080/ADR-087 untouched by these follow-ups.
- `fixer-review-r13`: its DOCS_DELTA declares no maintained-doc statement changes. Its
  `values-es` escape/period corrections are noted in the `res/values-es` CODE_MAP notes for
  resource accuracy; its `SongVideoStore`/`VideoThinSeekBar` hardening did not require doc edits
  or an ADR.

## Decisions

- Resource counts were refreshed from the integrated tree with
  `python -X utf8 openspec/changes/es-merge-r13/validate.py` (`RESULT: OK`, 2151 resources /
  2131 strings / 11 plurals / 9 arrays, 147 justified skips, regional hashes unchanged).
- No new ADR and no ADR edits: the restore feedback deferral reuses ADR-047's Settings recreate
  and the existing `AuroraFeedback` host.
- Original run-13 feature wave documentation was not reapplied; only follow-up changes above
  were touched.
