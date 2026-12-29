# REVIEW — review-block-anchor-fw12e

- **Reviewer:** `review-block-anchor-fw12e` (report-only; no source/resource/build/device edits,
  no Gradle/lint/build run, no device/emulator/adb access, no internal agents).
- **Model:** DeepSeek V4.1 Flash MAX (`opencode-go/deepseek-v4.1-flash`, effort MAX).
- **Scope (user override):** only the two-file block-drag fix delta from pre-fix tree
  `REVIEW_FROM_TREE = 5331a40a75a796f051cf8dc525c4b3526a201887` to inherited
  `PATCH_BASE = 4e1234aa09cc3b8f9faf29236f6b427deb1bf791`, excluding report notes. This is a
  static review; it is not a device measurement. No new build/emulator session was run.
- **Delta inspected:** `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt`
  (+33/-8) and `QueueReorderDrag.kt` (+6) only for source; the other six changed files are the
  fixer's `openspec/changes/fixer-block-anchor-fw12e/` records. Working tree equals `PATCH_BASE`.
- **Build evidence (reused):** the new full five-task gate receipt
  `qa-artifacts/fw12e/gate-final.json` (IntegrationTree `4e1234aa`, ExitCode 0, CompletedAt
  2026-12-21T09:26:53-08:00, DaemonStoppedUnderLock true) and log
  `logs/fw12e-5task-20261221-091952.log` (`assembleGithubDebug`, `lintGithubDebug`,
  `assembleFdroidDebug`, `assemblePlaystoreDebug`, `assembleGithubRelease
  -PallowDebugSigning=true`; all present, `BUILD SUCCESSFUL in 6m 58s`).
- **Records read:** kit `qa-artifacts/fw12e/qa-queue-fw12e.{md,json}`, fixer
  `QA_REPORT.md`/`DOCS_DELTA.md`/`PROGRESS.md`/`proposal.md`/`tasks.md`, and the archived fixer
  evidence copied under `qa-artifacts/fw12e/workers/fixer-block-anchor-fw12e/runtime/...`
  (`analysis-c1-*.json`, selected-state proofs, `db-c1-block-drop-{before,after}.txt`,
  `result-c1-block-drop.json`, `final-verification/VERIFY_RESULT.txt`). Accepted prior
  `rereview4-fw12e` covers unchanged playback/focus/persistence/activation code.

## VERDICT: PASS

## PERSISTENCE_ACTIVATION_UNCHANGED: PASS

The source delta changes only queue-screen drag/animation composition and the drop-reveal
scroll request. It does not touch `moveQueueBlock`, the playback service, `PlaybackStateWriter`,
`PersistentStorage`, `NamedQueueRepository`, queue activation/binding, playback state,
preferences or any persistence path. The only call into playback remains the existing
single `playerViewModel.moveQueueBlock(selectedKeys, target)` at `QueueScreen.kt:2203`.
Queued persistence/activation behavior is therefore unchanged, supporting retention of the
already-passing `qa-persist-fw12e` and `qa-queue-fw12e` Cases 2-5.

---

## Checks against the fixer delta

### 1. Selected-block placement ownership and anchor path — PASS

- `QueueScreen.kt:1994` defines `blockDraggingThisRow = blockDragActive && isSelected`.
  For those rows `ReorderableItem` keeps the existing anchor-compensation layer
  (`:2005-2033`: `zIndex(1f)` plus `graphicsLayer` read at draw time using
  `blockDragAnchorInitialTop - anchorTop`, `blockDragDelta.y`, `blockDragGrabExtraPx`,
  fallback `blockDragLayoutCompensationPx + blockDragScrollY`).
- `QueueScreen.kt:2034-2046` now passes plain `Modifier` instead of `animateItem` when
  `blockDraggingThisRow`, removing the item-animator `placementDelta` that double-compensated the
  anchor layer during compaction. Non-selected rows, single-row reorderable drags and the
  post-drop hold (`queueRowsAnimatePlacement` via `holdQueueRowAnimation()`, `:815-818`) keep
  their existing `animateItem`; `clearSelection()` (`:1229-1242`, called at `:2210`) clears
  `selectedKeys`/`blockDragActive`, so `animateItem` returns for all rows on drop.
- **Anchor path unchanged by the reveal correction:** the reveal hunks are confined to
  `QueueDropReveal.originOrder` (`QueueReorderDrag.kt:29-38`), the import/constant
  (`QueueScreen.kt:220,241`), `requestDropReveal` (`:820-826`), the reveal effect
  (`:844-894`) and the extra `originOrder` argument at block drop (`:2204-2209`). No reveal hunk
  touches the anchor state (`blockDragAnchorKey`, `blockDragAnchorInitialTop`,
  `blockDragGrabExtraPx`, `blockDragLayoutCompensationPx`, `blockDragScrollY`), the
  `graphicsLayer` block, `compactDragGrabCompensationPx`, `startCompactAnchorScroll` or the
  compaction row layout. v1 anchor measurements remain applicable to the final source.
- `blockDragActive` still applies only in the active queue with selection count >= 2
  (`:2114-2131`), unchanged. No reduce-motion path is altered (only a skipped placement
  animation; the compact transition and reveal animations are unchanged).

### 2. Bounded latest-order reveal and cancellation — PASS

- `QueueScreen.kt:844-848` reads the latest `previewQueue`/`displayQueue`, `queueContentOffset`
  and `queueContentBottom` through `rememberUpdatedState` instead of the stale drop-composition
  capture.
- Block `onDragEnd` (`:2204-2209`) passes `displayQueue.map { it.key }` evaluated in the
  `pointerInput(song.key, displayQueue, selectedKeys)` callback (`:2134`), i.e. the pre-drop
  displayed key order; `moveQueueBlock` runs before it and is asynchronous, not mutating the
  captured list.
- In the reveal effect (`:849-894`), if `originOrder` is non-empty and the latest order still
  equals it, `withTimeoutOrNull(1200 ms)` waits on `snapshotFlow { revealPreviewQueue ?:
  revealDisplayQueue }.first { keys != originOrder }`. This is event-driven bounded waiting (no
  polling loop, no main-thread IO, one O(n) key compare per emission, bounded 1200 ms); a no-op
  or failed move falls back to the current order after the bound. Single-row drops pass the
  default empty `originOrder` and keep the existing preview-order path. The destination index is
  resolved from the updated order/preview and scrolled minimally with the latest content offset
  and bottom inset.
- Cancellation: every request increments `dropRevealToken` (`:820-826`) so the keyed
  `LaunchedEffect(dropRevealRequest)` restarts and cancels any pending delay/wait/scroll;
  `LaunchedEffect(shownQueueIdentity)` clears `dropRevealRequest = null` (`:899`), cancelling a
  pending reveal on queue switch.
- Non-blocking observation (not a new blocker): after the bounded wait the effect does not
  re-check `latestReorderGestureActive` (it is checked once after the 220 ms delay at `:852`);
  this matches the pre-existing behavior, the extra window ends as soon as the move publishes and
  a subsequent `listState` scroll mutation cancels animation. Low risk, no change requested.

### 3. Exactly-once commit, no-op, autoscroll invariants — PASS

- Commit remains the single `playerViewModel.moveQueueBlock(selectedKeys, target)` call
  (`:2203`) guarded by the existing zero-movement guard (`blockDragDelta != Offset.Zero ||
  blockDragScrollY != 0f`) and `target != null`; `clearSelection()` follows once. The reveal
  effect performs only scrolling, no mutation. No new move/commit/persist call was added.
- Archived evidence spot-check confirms: block `[436,431]` moved from index 0 to 16 exactly once
  (53 rows preserved, single diff pair in `db-c1-block-drop-{before,after}.txt`), selection
  cleared, revealed titles visible at post-state bounds `[154,106,254,138]` /
  `[154,217,245,249]`; playback stayed on the same active `Music` queue, paused, position 11020
  unchanged with the current-item index remapped 4 -> 2 by the existing move semantics. The
  fixer's restore verification (`VERIFY_RESULT.txt`) matches the baseline tar/ordered-rows hashes.
- Autoscroll loop (`:1379-1432`) and drop-target computation are unchanged by the delta.

### 4. Fixer measurement evidence vs the original QA failure — PASS (as reported evidence)

- Original failure `qa-queue-fw12e` Case 1: true block-drag anchor bounced up to +54 px after an
  anchored first compact frame. Fixer `QA_REPORT.md` records anchor measurements on v1 APK
  `29212e18...` (anchor fix only) and drop/reveal on v2 APK `c0ab84f9...` (final source);
  archived `analysis-c1-*.json` match the reported numbers (top: 43 compact frames, range
  0.0 px, first/last y 496.5; middle: 46 frames range 0.0 px, static -3.0 px glyph offset;
  bottom: 45-window frames at y 736.0 with one analyzer low-confidence frame i=52 score 0.844 at
  the same y, disclosed in the report; single-row control 45 frames range 0.0 px). Selection
  proofs (`state-c1-block-*-selected-top` / `state-c1-block-top-pre`) positively contain
  `2 selected` and `Cancel`, matching the selected-count >= 2 gating.
- Honest limitation retained per user scope: a long bottom-edge block-drag hold that scrolls the
  grabbed lazy item out of composition cancels the drag with selection retained (pre-existing,
  documented in fixer QA_REPORT/DOCS_DELTA; shorter hold + drop commits/reveals once). Not
  expanded here.

### 5. Performance, accessibility, security, flavor/Koin/lifecycle — PASS

- No idle polling, background work, wakelock or main-thread IO; new work is one bounded
  `snapshotFlow` wait (event-driven) and cheap `rememberUpdatedState` holders.
- No semantics/string/accessibility change (no new labels, no `LocalContext.getString`); no
  input, network, crypto, file or secret-handling change.
- No Koin module, flavor source set, manifest, resource, preference, Room schema or lifecycle
  change; both files are shared `src/main` Compose UI; the full five-task gate covers github,
  fdroid and playstore plus lint and release assembly.

## DOCS_DELTA / maintained docs

No maintained-doc update is required from this review. The existing `docs/FEATURES.md` queue
bullet already states the anchor and dropped-row-visible contract; optional implementation-only
`docs/CODE_MAP.md` notes remain in the fixer's `DOCS_DELTA.md` (no ADR, no `MISSING_FEATURES` or
`AGENTS.md` change needed under the finish-only scope).

## Required protocol notes

- No source, maintained docs, versions, tests, config, README/metadata/contributor or
  translation edits; no git history/commit operations; no subagents.
- Only files written: `openspec/changes/review-block-anchor-fw12e/{proposal.md,tasks.md,REVIEW.md,DOCS_DELTA.md,STATUS}`.
- No blocking findings; `STATUS` = `DONE review-block-anchor-fw12e`.
