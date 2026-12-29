# DOCS_DELTA — docs-fw2 (run-9 fix wave 2 final docs sync)

The five fix-wave-2 deltas were read and their claims checked against the integrated sources
before editing. `docs/CODE_MAP.md` and `docs/FEATURES.md` already contain these updates in this
worktree; no further copy is needed for those two files.

## Applied — `docs/CODE_MAP.md`

- `ui/theme/AuroraMotion.kt` — entry now covers `AURORA_CONTENT_SWAP_ANIMATION_MS` (140) and
  `auroraContentSwapTween()` alongside the 260 ms navigation motion.
- `ui/screen/queue/QueueScreen.kt` — responsibilities now describe the frame-synchronised queue
  search pill (`Modifier.searchPillChromeOffset()`), `followShellChrome`, the one 140 ms
  `graphicsLayer` fade (including the first real saved-queue selection from a null identity via
  `hasSeenShownQueueIdentity`, with a fresh epoch-keyed auto-locate guard per switch) and the
  synchronously gated placement animation; notes record the browse-load fade timing, the kept
  list position on activation, the shuffle-offset limitation, the frozen drag layout,
  release-pointer drop resolution, handle long-press/swipe suppression and `neverEqualPolicy`
  for duplicate rows.
- `ui/screen/queue/QueueReorderDrag.kt` — new entry for `QueueDragRow`,
  `findBlockDropTarget` and `resolveQueueDropIndex`; consumed by `QueueScreen`.
- `playback/PlaybackService.kt` — notes record that a named-queue switch rebuilds the timeline
  in stored order; the restored shuffle order anchors at stored row 0 for AllSongs and uses the
  mapped restored/tapped start index for BelowCurrent (ordered-prefix boundary).
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — role in the main entry, the run-9
  updated bullet and the notes now cover `ImeChromeAnimation`, `imeChromeBottomInset`,
  the per-frame mini-player peek and the one-frame deferred settled apply; the 260 ms tween is
  scoped to navigation/More row changes.
- `ui/component/base/AbsRecyclerViewFragment.kt`, `ui/component/base/QuickSearchSupport.kt`,
  `extensions/resources/ViewExt.kt` — pinned-field margins follow the shared IME frames;
  `setBottomMarginNow` cancels a running margin tween; the legacy stacked base is preserved.
- `ui/component/compose/FloatingChrome.kt` — entry gains `Modifier.searchPillChromeOffset()`
  and the layout-phase/no-per-frame-recomposition note.
- `ui/component/base/ImeChromeAnimation.kt` — new entry next to `ImeInsets.kt`.
- `ui/adapters/song/PlaylistSongAdapter.kt` and `res/layout/item_list.xml` — entries record the
  leading 36 dp `drag_view`, the hit-tested handle and the full-order save on pause.
- The run-9 section intro now lists the five fix-wave-2 deltas; `empty-icon-fw2` is noted as a
  placement-only fix with no entry change (its delta also required none).

## Applied — `docs/FEATURES.md`

- Queue screen bullet: shown-queue switch keeps the saved order and uses one 140 ms fade; a song
  tap keeps the saved order and starts at the tapped stored index, while with shuffle on the live
  view follows the shuffle walk (row-zero anchor normally, tapped-row prefix for BelowCurrent) and
  the Locate pill is the recovery.
- Queue drag: release-pointer drop target, one commit, handle press never enters selection,
  swipe disabled while dragging, frozen padding/scroll inset.
- Standard search field and Quick search bullets: frame-synchronised pill + mini-player block.
- Playlist management: leading 36 dp visual column (not the queue rows' 48 dp hit box), row
  order handle/cover/title/overflow, saved on pause and hidden while locked/filtered/ghosted.
  The pre-existing 36 dp/TalkBack limitations stay in the review report, not in this
  feature bullet.

## Correction pass — `fixer-review-fw2` / early CODECHECK

The review corrections were folded into the existing entries after checking the current source in
the integrated tree (`_integration9` / tree `b2bf629e`). This pass changed no source and did not
reseed.

- **QS-1:** `PlaybackService` notes now distinguish the AllSongs row-zero anchor from
  `BelowCurrent`, which seeds the ordered-prefix boundary with the mapped restored/tapped start
  index. The docs no longer imply a single row-zero anchor for every shuffle behavior.
- **QS-2/QS-3:** `QueueScreen` responsibilities/notes now document the epoch-keyed 1.2 s
  auto-locate guard and `hasSeenShownQueueIdentity`, so the first real saved-queue selection from
  a null identity fades like any other switch.
- **QS-4:** the first composition of a new shown queue is placement-animation-free through the
  identity change derived during composition; the stale edit hold is cleared on a shown-queue
  change.
- **QS-5:** the queue docs now say the **saved order and tapped playback index** are preserved;
  with shuffle on the live list follows the shuffle walk and can keep an offset that no longer
  points at the tapped row, so it is not auto-scrolled and the Locate pill is the recovery. The
  old "keeps showing its stored order" claim is gone.
- **PH-1:** the false "same 36 dp column as the queue rows" claim is removed from FEATURES and
  CODE_MAP. CODE_MAP records the actual 36 dp visual column versus the queue song row's 48 dp hit
  box and the queue manager's 32/48 dp; the pre-existing TalkBack/no-reorder-action limitation
  stays in the review report rather than becoming a feature-list warning.
- **Motion accuracy:** the queue responsibilities now say colour/corner 400 ms tweens and the dim
  `spring()` snap during the fade, not a 400 ms dim tween.
- **PlayerViewModel:** the run-9 `PlayerViewModel.kt` bullet records that the queue-switch patch
  touches the file only through a KDoc clarification on `playNamedQueueSong` (stored `queueIndex`
  and the saved-order rebuild); no executable code changed there.
- **Scope:** the corrected ADR-082/AGENTS wording from `fixer-review-fw2` remains for the ADR
  owner; this pass keeps the Wave 2 no-ADR/no-AGENTS scope and does not edit those files.

## Not applied (FW2 scope override)

Per the subdirector FW2 override, this pass intentionally did not edit ADRs, `AGENTS.md`,
`docs/MISSING_FEATURES.md` or `docs/agents/domain.md`. These pending items from the feature
deltas remain for the ADR/docs owner:

- `queue-switch-fw2`: ADR-082 amendment (stored-order switch note, the fade-only swap
  consequence, and the `fixer-review-fw2` AllSongs row-zero vs BelowCurrent prefix wording) and
  the AGENTS.md code-map additions.
- `ime-sync-fw2`: ADR-083 addendum for the keyboard chrome stacking and frame-synchronised
  motion; the per-screen audit table in that delta is evidence, not a docs entry.
- `queue-drag-fw2`: AGENTS.md/domain mention of `QueueReorderDrag.kt` as the drag-geometry owner.
- `queue-drag-fw2` and `playlist-handle-fw2` both report no `docs/MISSING_FEATURES.md` change;
  `empty-icon-fw2` reports no change to any doc area.

## Decisions

- The queue and IME behavior is documented once in the owning per-file entries; the run-9 section
  only links the fix wave, so the same paragraph is not duplicated.
- Root causes stay in the feature `DOCS_DELTA.md` files (stale drop callbacks, mirrored-preview
  lag, layout changes under the finger, handle hold, duplicate-song equality, XML child order).
  The project docs keep the resulting behavior instead of the debugging history.
- No app code, Room schema, preference, string, version or test change; docs-only tree.

## Verification

- `.orchestra/build-gate.ps1`: BUILD SUCCESSFUL (exit 0), no `e:` errors; re-run after the
  `fixer-review-fw2` correction pass.
- Source claims were checked in the read-only integrated tree `_integration9` at tree
  `b2bf629e` (PlaybackService shuffle seed, QueueScreen state/animations, PlayerViewModel KDoc,
  `item_list.xml`); no source was edited or reseeded here.
- Diff reviewed against `.orchestra/PATCH_BASE`; only `docs/CODE_MAP.md`, `docs/FEATURES.md` and
  this change folder differ. No lint, emulator or device run by this worker.
