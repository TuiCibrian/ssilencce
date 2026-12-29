# Proposal — es-qa-fix-r13 (RUN13 Spanish QA fixer)

## Why

The archived final Spanish QA (`emulator-qa-es-r13`, 24 PASS / 8 FAIL / 2 BLOCKED) found a
small set of actionable neutral-Spanish/code/layout defects [N] on top of the frozen regional
exceptions [R]. These are F6–F15 and the shared-layout inheritance F21: one hardcoded
English accessibility label pair on About, the Playlists header overlap, sleep-timer label and
quick-chip clipping, Home card word splitting, theme-selector clipping, repeat-option clipping,
lockscreen settings title clipping, profile card/stats/header clipping, backup-options
clipping and edit-editor title/template clipping (all at font scales 1.0/1.3).

## What Changes

- F6: `AboutScreen` icon buttons use the existing translated `view_profile_on_github` and
  `write_an_email` resources (English + regional Spanish; no duplicate key in `values-es`).
- F7: `AuroraHeaderScroll` re-anchors an already-laid-out pinned `RecyclerView` to position 0
  when the app-bar header padding is applied late, fixing the Playlists shortcut header
  overlapping the status bar in all locales (including English and es-ES).
- F8–F15/F21: bounded reusable layout repairs (wrapping labels/summaries, content-sized
  FlowRow sleep chips, compact Home/theme tiles/labels, 2-line stat/favorite/template labels)
  plus concise neutral Spanish wording in the existing `values-es/strings.xml` keys that are
  absent from the frozen regional files.
- Nothing in `docs/`, `AGENTS.md`, `metadata/`, README, versions, dependencies, Room schema,
  test configuration, other locales, or `values-es-rES`/`values-es-rUS` is touched. No
  emulator/device work, no full flavor builds (integration full gate follows).

## Impact

- 8 Kotlin files, `res/layout/preference_general_theme.xml`,
  `res/values-es/strings.xml` (10 value rewrites), plus `openspec/changes/es-qa-fix-r13/*`
  reports. Regional Spanish files remain byte-identical.
