# DOCS_DELTA — queue-drag-start-fw12e

Worker: `queue-drag-start-fw12e` (RUN 12 fix wave 5). No maintained docs, versions, tests,
README, metadata, contributor info, translated strings, Room schema or preferences were edited.
Room stays v12; no new string, preference, dependency or ADR.

## Root causes

1. **Compaction moved the list under the finger at drag pickup.** `QueueScreen` switched every
   row to the compact 28 dp layout (`queueCompactDrag`) as soon as a single-row handle drag
   (`reorderInfo != null`) or multi-select block drag (`blockDragActive`) started, and
   `Modifier.animateContentSize` animated every row height over 180 ms. Rows above the picked
   row shrank upward, moving the picked row's layout slot (and the whole list content) by the
   total reduction of the rows above it (hundreds of dp near the bottom of the viewport).
2. **Single-row content reflowed out from under the finger.** The reorderable library pins the
   dragged item's pre-compaction top offset (`draggingItemInitialOffset`) while the compact
   row is only 28 dp tall and its grip is centered at 14 dp, so the compact row/handle moved
   16-24 dp away from the grab point and the pinned visual row floated over compacted slots.
3. **Block drag had no compaction compensation.** Selected rows used
   `graphicsLayer { translationY = blockDragDelta.y + blockDragScrollY }` with no compensation
   for the compaction-induced layout offset change, so the picked selection drifted upward by
   the shrink of all rows above it; `blockDragPointerY` was also based on the stale
   pre-compaction `sourceCenterY`, and the block drop target was only refreshed on drag events
   (not when rows compacted/scroll under a stationary finger).
4. **Drop resolution used raw finger coordinates against compacted slots.** The compact row's
   grip is centered at 14 dp while the finger sits at the pre-compaction grab offset (about
   30 dp Aurora / 38 dp classic); releasing without moving could resolve the next row's slot,
   and the single-row path had no guard for a zero-movement release.

## What changed

- `ui/screen/queue/QueueReorderDrag.kt`: added `compactDragGrabCompensationPx` (grip-centered
  offset for a compacted row) and `compactDragAnchorShiftPx` (sum of full-to-compact height
  reductions of visible queue rows above the anchor).
- `ui/screen/queue/QueueScreen.kt`:
  - At drag start (single-row handle and block) captures the anchor row's pre-compaction slot
    and pointer offset, then anchor-scrolls the list backward by the rows-above compaction
    shift over the same 180 ms `FastOutSlowInEasing` curve (`listState.animateScrollBy`), so
    the picked row keeps its viewport slot and the surrounding rows compact around the finger.
    The anchor scroll is cancelled on a single-row preview swap, drag end/cancel, selection
    clear and shown-queue switch.
  - Centers the compact picked row under the finger from the first compact frame: single-row
    applies the grab compensation on the row content layer; block drag applies it plus a live
    anchor-slot compensation (`initialTop - currentAnchorTop`) in the shared selected-row
    `graphicsLayer`, with a frozen layout-compensation fallback plus edge-scroll offset when
    the anchor row leaves composition. Both reset on drag end/cancel.
  - Tracks the pointer viewport Y on every pressed pointer event (including drag start) so
    single-row drop resolution and block drag use live finger coordinates; block drag reads the
    live pointer and refreshes `blockDropTarget` from layout passes (compaction/edge scroll),
    and resolves the block target freshly at release (zero-movement release is a no-op).
  - Maps single-row release coordinates into the post-compaction slot frame
    (`pointerY - dragGrabCompensationPx`) before `resolveQueueDropIndex`, with a no-pointer-move
    guard. Existing compact rows, edge autoscroll acceleration, commit-once drop and 220 ms drop
    reveal are unchanged.

## Decisions

- **Anchor scroll amount uses visible queue rows only** (`visibleItemsInfo` above the anchor,
  excluding non-song items such as the Aurora header/selection bar): LazyList anchors the first
  visible item, so only those rows' height changes move the picked row's slot. A 1 dp
  over-estimate for the current-song row's omitted Aurora divider is visually negligible.
- **Top-of-list clamp:** when the list is at its absolute start and cannot scroll backward the
  `animateScrollBy` consumes what is available; the picked row remains pinned under the finger
  via the drag translation compensation and the release guard prevents a zero-movement jump.
  No extra overscroll/padding behavior was introduced.
- **No new gesture:** long-press still enters selection; block drag remains the multi-select
  handle drag on the active playback queue (ADR-082). Shown non-active queues use the fixed
  single-row handle drag.
- **No new preference/string/Room/ADR:** UI-only queue drag geometry fix.

## docs/FEATURES.md

In the **Queue screen** bullet (section 5), after the compact-drag sentence add:

- `Starting a drag anchor-scrolls the list over the same 180 ms compaction curve so the picked
  row keeps its viewport slot while surrounding rows compact around the finger; the compact row
  stays centered under the touch point from the first frame (single-row handle drag and
  multi-select block drag), block drag tracks the live pointer and refreshes its drop target as
  rows compact or edge-scroll, and the drop resolves in the post-compaction row frame with a
  zero-movement release guard.`

## docs/CODE_MAP.md

Update existing entries:

- `ui/screen/queue/QueueReorderDrag.kt` — add to Responsibilities: `compactDragGrabCompensationPx`
  (grip-centered compact-row offset from the captured pointer) and `compactDragAnchorShiftPx`
  (full-to-compact height reduction of visible queue rows above the drag anchor used for the
  anchor scroll).
- `ui/screen/queue/QueueScreen.kt` — add to Responsibilities/Notes: drag-start anchor scroll
  (`animateScrollBy` with the 180 ms compact tween, cancelled on swap/stop/cancel/queue switch),
  finger-centered compact row compensation for single-row (inner `graphicsLayer`) and block
  (shared dynamic selected-row `graphicsLayer` with frozen fallback and edge-scroll offset),
  live pointer viewport tracking on every pressed pointer event, block target refresh from
  `snapshotFlow { listState.layoutInfo }`, fresh block target resolution at release with
  zero-movement no-op, and single-row drop coordinates mapped by `dragGrabCompensationPx`.

## docs/MISSING_FEATURES.md

No change: queue drag defect fix, not a missing Musicolet feature.

## AGENTS.md / docs/agents/domain.md

No ADR count change. If the condensed queue area is refreshed, mention that drag pickup
anchor-scrolls compaction around the picked row and keeps the compact row centered under the
finger for single-row and block drags.

## Verification

- Formatted `QueueScreen.kt` and `QueueReorderDrag.kt` with `scripts/ktlint.ps1 format`.
- Shared two-slot build gate green for `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` (final combined run
  BUILD SUCCESSFUL, exit 0; see QA_REPORT.md for individual runs and daemon-stop retries).
  `./gradlew --stop` run after the final gate. Own fixed measurement build
  `:app:assembleGithubDebug` succeeded earlier at 14:32
  (`sha256 d28df328e3c7b7364e600060c2985ca4846e509a31a2bb4f3e3bcea364f57e81`); no source
  changes/audit/builds in the measurement-finish continuation.
- Device measurement (sole silent `ssilencce-mcp` lease, one registered case): single-row
  pickup `nonactive-top` BEFORE/AFTER numeric frame proof. BEFORE (play-list APK) picked
  title stayed at y=247 vs pointer y=296 (-49 px constant). AFTER (fixed measurement APK)
  first compact frame was y=310 vs pointer 296 (+14 px), and from analysis frame 57 through
  cancel the picked `Sub Two C` row was not rendered/detected while the compact list started
  at `Sub Two B`. **Outcome: APP FAIL** for a separate fixer; remaining modes/variants were
  not executed and are listed honestly as pending final queue QA / known POCO injection
  checks in QA_REPORT.md. Not claimed as PASS.
- Restore: exact original pre-mutation baseline archive restored unchanged; full device
  tree/file hashes, ordered rows, table counts, logical dump and settings equal baseline;
  raw DB re-extracted after SQLite checks equals baseline; own fixtures removed; guest sync;
  graceful `-KillEmulator` helper stop, actual qemu exit after 20.9 s; `.orchestra/DEVICE_RELEASED`
  written after proof.
