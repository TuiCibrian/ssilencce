# DOCS_DELTA — merger-queue-fw12d

Integration merge of `queue-order-switch-fw12d` onto the seeded selection-shape tree
`e96fe7e5` (`queue-select-shape-fw12d` inherited). No maintained docs, source outside
the patch, version, schema, preferences, tests or non-English strings changed.

## What was merged

- The complete `queue-order-switch-fw12d` patch: `NamedQueueBrowserEntry.kt`,
  `PlaybackService.kt`, `PlayerViewModel.kt`, `QueueScreen.kt`, `strings.xml`
  (`queue_timeline_loading`) and all five `openspec/changes/queue-order-switch-fw12d/`
  artifacts (DOCS_DELTA, QA_REPORT, proposal, tasks, STATUS).
- `PlaybackService.kt`, `PlayerViewModel.kt`, `NamedQueueBrowserEntry.kt` and
  `strings.xml` applied cleanly and match the source patch post-images.
- `QueueScreen.kt` applied all 15 patch hunks; the only conflict was `selectionEnabled`.
  Resolution combines both briefs:
  `val selectionEnabled = !activeTimelinePending && !queueLocked && queueQuery.isBlank()`
  — selection mode works on a shown non-active saved queue (shape brief) and is
  disabled while the active timeline binding is pending (order-switch brief).
  `activeTimelinePending` is only true while `viewingActiveQueue`, so the shown
  non-active saved queue keeps selection; row interactions, block drag, swipe, locate
  and the selection bar remain gated during pending; block drag stays active-queue only.
- All inherited selection-shape changes remain: `AuroraDesign.cornerRadius` in every
  row state/theme, uniform `horizontal 6 dp / top 6 dp / bottom 4 dp` outer padding,
  shared selected background with the 2 dp accent stroke on selected current rows,
  selection cleared on shown-queue change, selection bar radius/move hint, and rounded
  `rect_selector_strong`. All order-switch changes remain: `queueTimelineQueueIdFlow`,
  `pendingQueueBinding`, stale-pass discard, loading/unshuffled bridge, browsed view
  clearing, combined `MOVE_QUEUE_BLOCK` + `EXTRA_SHUFFLE_STATE` command.

## For docs-sync

Apply both existing deltas (`openspec/changes/queue-select-shape-fw12d/DOCS_DELTA.md`
and `openspec/changes/queue-order-switch-fw12d/DOCS_DELTA.md`) with these combined
clarifications where they overlap in `ui/screen/queue/QueueScreen.kt`:

- `docs/FEATURES.md` **Queue screen** bullet: selection mode works in both the active
  queue and a shown non-active saved queue, with the same configured corner radius and
  outer margins (no height jump), while the active timeline is pending selection and
  row actions stay gated; block drag remains active-queue only; switching the shown
  queue clears selection. Include the order-switch wording: switching/resuming a saved
  queue never renders departed rows or intermediate orders — shuffled targets show the
  loading state, unshuffled browsed resumes bridge their stored rows key-for-key, and
  in-place special shuffle applies in one command.
- `docs/CODE_MAP.md` `QueueScreen.kt` entry: add that selection mode is enabled for a
  shown non-active saved queue and gated by `!activeTimelinePending`; alongside the
  inherited `AuroraDesign.cornerRadius` / shared-inset / selected-stroke notes and the
  order-switch `queueTimelineQueueIdFlow` / loading / bridge / browsed-id clearing notes.
- `docs/CODE_MAP.md` `PlaybackService.kt`, `PlayerViewModel.kt`,
  `NamedQueueBrowserEntry.kt` entries and `AGENTS.md` condensed bullets: apply the
  `queue-order-switch-fw12d` DOCS_DELTA additions unchanged.
- No ADR change (ADR-082 clarification is already in the selection-shape delta; no new
  ADR). `docs/agents/domain.md` ADR count unchanged.

## Verification

- Formatted touched Kotlin files with `scripts/ktlint.ps1` (no diff).
- Shared two-slot compile gate with `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`: first attempt hit
  a transient Kotlin compiler heap OOM on fdroid; retry passed (`BUILD SUCCESSFUL`).
- Focused self-review vs `PATCH_BASE` (`e96fe7e5`): only the 10 patch files and this
  merger's openspec directory differ; no conflict markers; no changes to playback or
  shuffle order, repeat, drag/swipe or Locate semantics.
