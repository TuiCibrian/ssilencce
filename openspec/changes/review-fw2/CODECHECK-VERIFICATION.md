# CODECHECK-VERIFICATION - review-fw2 fixer delta verification

Date: 2026-12-09.
Worker: review-fw2. Read-only verification; no app code edits, no reseed, no builds, no lint, no
devices/emulators, no internal agents.

- Seeded review snapshot: `33ec7db89ace0e83e14b62e9613efb1ebf58208e` (`.orchestra/PATCH_BASE`).
- Authoritative corrected tree: `b2bf629ee9f7f2247fc3decfff7cbdb954130302` (exact pin).
- Fixer delta: `git diff --name-status 33ec7db8 b2bf629e` contains exactly
  `app/src/main/java/com/ssilencce/playback/PlaybackService.kt`,
  `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt` and
  `openspec/changes/fixer-review-fw2/{DOCS_DELTA.md,STATUS,proposal.md,tasks.md}`. No runtime,
  verify/results, PNG, hook or config files are part of the code delta.

The full five-feature findings are in `CODECHECK.md`. This file verifies the fixer's QS-1..QS-4
closures, the exact BelowCurrent boundary, the epoch guard, the null-identity initialization, the
first-composition placement gate, and the preserved drag/IME invariants at `b2bf629e`.

## QS-1 - CLOSED - conditional BelowCurrent ordered-prefix boundary

Source at the authoritative pin:

- `PlaybackService.kt:3624-3633` computes
  `shuffleFirstIndex = if (Preferences.shuffleBehavior == ShuffleBehavior.BelowCurrent) startIndex else 0`,
  then calls `setStandardShuffleEnabled(extras.getBoolean("shuffleEnabled"), firstIndex = shuffleFirstIndex)`.
- `startIndex` is the mapped restored/tapped row: `savedToRestored` is built at
  `PlaybackService.kt:3538-3553`, and `var startIndex` is only assigned from
  `savedToRestored[savedStartIndex]` when that mapping is `>= 0`.
- `PlaybackService.kt:3089-3098` passes
  `keepPrefix = Preferences.shuffleBehavior == ShuffleBehavior.BelowCurrent` to
  `ImprovedShuffleOrder`.
- `ImprovedShuffleOrder.kt:257-273` implements the ordered prefix as
  `prefixEnd = firstIndex.coerceIn(0, length - 1)`, emits `0..prefixEnd` in timeline order, and
  shuffles only the remaining `prefixEnd + 1 until length` rows.
- `PlaybackService.kt:3611` still calls `setMediaItems(restoredItems, startIndex, ...)` with the
  timeline in stored order; the shuffle seed only changes the `ShuffleOrder`, not the timeline
  or the named-queue rows.

Boundary checks:

| Case | `startIndex` passed | Prefix result | Assessment |
|---|---|---|---|
| Tap/resume row 0 | 0 | row 0 ordered, rest shuffled | Correct normal BelowCurrent behavior |
| Tap/resume row N | N | 0..N ordered, N+1..last shuffled | Correct; the setting promises the rows up to current stay ordered |
| Tap last row | last | whole queue ordered | Correct (coerced to last valid index; nothing left to shuffle) |
| Mapped row is missing (`savedToRestored < 0`) | 0 | row 0 ordered, rest shuffled | Safe fallback; the requested row cannot be played |
| Empty queue / length 0 | 0, guarded | `IntArray(0)` | Safe; `setStandardShuffleEnabled` handles empty length |
| `shuffleEnabled=false` | ignored by `enabled=false` branch | shuffle off | Safe; no firstIndex use |

Playback order: `setMediaItems` keeps `startIndex` as the current row; `setStandardShuffleEnabled`
does not rotate the timeline. Next/previous under shuffle follow the permutation from the
current row, matching a normal shuffle activation at that row. Saved media order, tapped
playback index, Play Again counters (queue id + media id) and the same-source Replace/Merge path
are unchanged. AllSongs still passes `firstIndex = 0`, preserving the no-tap-rotation fix.

Residual: the live queue under shuffle still follows the shuffle walk (QS-5), which docs-fw2 is
correcting; it is not a saved-order rewrite. No QS-1 code residual found.

## QS-2 - CLOSED for the reported defect; Low hardening residual

Source:

- `QueueScreen.kt:552-555` `suppressQueueAutoLocate()` sets the boolean and increments
  `queueAutoLocateGuardEpoch`.
- The identity-change effect calls it at `QueueScreen.kt:568`; the browse-activation effect calls
  it at `QueueScreen.kt:606`.
- The reset effect is keyed on the epoch (`QueueScreen.kt:618-623`): every increment restarts a
  full 1.2 s window, so a rapid second switch is no longer covered only by the remainder of the
  first timer.
- The auto-locate effect checks the boolean before its 100 ms `QUEUE_DEBOUNCE`
  (`QueueScreen.kt:992-996`). A switch changes `playQueue`/`position` (and usually
  `viewingActiveQueue`), which cancels/restarts this effect and re-reads the new guard.

Rapid-switch sequence verified in source: switch A->B (epoch 1, guard true, reset starts) then
B->C inside the window (epoch 2, guard true, old reset cancelled, new reset starts). The second
switch gets its own full bounded guard.

Low residual: the reset effect writes `suppressNextQueueAutoLocate = false` unconditionally
(`QueueScreen.kt:621`). If a new switch's handler runs in the same main-dispatch turn as the old
1.2 s delay resuming, before Compose cancels the old effect, the stale continuation can clear the
new guard. Suggested hardening: capture `queueAutoLocateGuardEpoch` before the delay and clear
only when it is still current, or set the boolean to true at the start of the new epoch effect.
This does not re-open the original rapid-switch defect, which is fixed.

## QS-3 - CLOSED - null initialization

Source:

- `hasSeenShownQueueIdentity` is a separate flag (`QueueScreen.kt:519`).
- `shownQueueIdentityChanged` is
  `hasSeenShownQueueIdentity && previousShownQueueIdentity != shownQueueIdentity`
  (`QueueScreen.kt:532-534`).
- The identity effect reads the previous identity and the seen flag, then updates both
  (`QueueScreen.kt:562-566`). It returns only for the very first composition or when the
  identity did not change; every later change, including `null -> savedQueueId` and
  `savedQueueId -> activeQueueId`, calls `suppressQueueAutoLocate()`, clears the stale edit
  hold, and fades (or queues the loading fade).

Verified scenario: start with no active named queue (`shownQueueIdentity == null`), open the
queue screen, select a saved queue. The first composition initializes; the selection sees
`seen=true, previous=null, shown=saved`, so `shownQueueIdentityChanged=true` and the identity
effect fades. The old early return on `previous == null` is gone. Screen recreation still treats
the first composition as initialization and does not fade, which is correct.

No QS-3 residual found.

## QS-4 - CLOSED - first-composition placement gate and stale edit hold

Source:

- The identity change is derived synchronously in composition
  (`QueueScreen.kt:532-534`); it is included in `queueSwapAnimating` (`:534`).
- `queueRowsAnimatePlacement` is `!queueSwapAnimating && (queueRowEditsAnimating || reorderInfo
  != null || reorderingQueue != null || blockDragActive || swipeRemovalPendingKeys.isNotEmpty())`
  (`QueueScreen.kt:537-548`); `animateItemModifier` uses it at `QueueScreen.kt:1500-1510`.
- The identity effect clears `queueRowEditsAnimating` on a shown-queue change
  (`QueueScreen.kt:570`), so a post-drop hold or swipe snackbar from the previous queue cannot
  turn placement back on for the first composition of the new rows.
- The first composition after an identity change has `shownQueueIdentityChanged=true` even
  before the swap effect runs; the new rows therefore start fade-only. If the queue is still
  loading, `pendingQueueSwapFade` keeps the gate on until the rows arrive and the fade starts.

Verified sequence: identity A->B (composition changed=true; placement off; effect sets previous
B and starts the fade; placement remains off via running/pending; after the fade placement
returns to edits-only). A post-drop hold from A is cleared before B's rows compose. The
QS-4 gate does not clear `reorderingQueue` or the pending swipe keys; the former is DR-3, the
latter only affects placement after the fade and is not a first-composition leak.

## Preserved drag invariants at b2bf629e

The fixer delta does not touch the drag geometry. Verified unchanged:

- Layout freeze: `holdLayoutStable` at `QueueScreen.kt:403`, `frozenQueueContentBottom`
  (`:451-456`), `frozenReorderBottomInset` / `queueReorderPadding` (`:478-484`).
- Release-pointer drop: `QueueReorderDrag.kt:60-76`, commit resolution at
  `QueueScreen.kt:684-708`, pointer tracker at `:1350-1365`.
- Captured order / stable keys: `reorderingQueue`/`reorderOrigin` with `neverEqualPolicy`
  (`:373-379`), `reorderOrigin = source` on drag start (`:1716`), key guard and media-id order
  check in `commitQueueReorder` (`:647-737`).
- Row height stability: the current-card inset is no longer tied to drag state
  (`QueueScreen.kt:1815-1825`); the highlight is frozen by `reorderCurrentIndex`
  (`:383,1512-1520`).
- Handle/swipe ownership: handle press tracker and `pressedHandleKey` (`:1652-1679`), swipe gate
  (`:1766-1777`), long-press suppression (`:1844`).
- Auto-locate/scroll-to-current skip during drag (`:1000-1007,1031-1038`).
- The shown-queue fade and drag tracker remain chained on the same LazyColumn; the fade stays
  list-only and the freeze applies only while a pointer/drag is active.

The new QS-4 identity gate disables placement during a swap but does not change these freeze,
pointer or swipe guards. The residual drag defects are DR-1 (duplicate preview relay), DR-2
(stale row-action indices during the held preview) and DR-3 (old preview across a shown-queue
change), all documented with source lines and reproducers in `CODECHECK.md`.

## Preserved IME invariants at b2bf629e

The fixer delta does not touch the IME files. Verified unchanged:

- One frame source: `ImeChromeAnimation.kt:48-83` callback; `imeChromeBottomInset` and listeners
  at `AbsSlidingMusicPanelActivity.kt:226-272,1033-1085`.
- Mini-player peek formula: `AbsSlidingMusicPanelActivity.kt:948-965`.
- View field margins: `AbsRecyclerViewFragment.kt:280-296,325-340`; `QuickSearchSupport.kt:84-90,
  127-137,194-205`.
- Compose queue pill: `FloatingChrome.kt:90-106`; `QueueScreen.kt:2204-2208` (dialog path keeps
  `followShellChrome=false`, `QueueFragment` unchanged).
- No per-frame recomposition of the queue list; no polling/background work.
- Limits remain: `DISPATCH_MODE_STOP` root ownership (`ImeChromeAnimation.kt:59`); the
  detach/re-attach listener is not restored (`:92-106`); the close-start end-state dispatch can
  start a navigation tween that the next frame cancels (`AbsRecyclerViewFragment.kt:137-144`;
  `QuickSearchSupport.kt:127-137`). None was introduced by the fixer; all are device-QA
  observations, not code regressions.

Merged interactions:

- **Queue switch + drag:** QS-4 disables placement on the first composition of the new rows; QS-3
  makes the first null-identity selection fade. DR-3 remains: the stale `reorderingQueue` is not
  cleared by the identity effect, so the new header/loading state can briefly render old rows.
- **Drag + IME:** the drag is disabled when the query is non-blank (`QueueScreen.kt:1586-1589`);
  with the keyboard open and a blank query the list content pads for the IME but the reorderable
  scroll threshold still uses the chrome-only inset, so bottom-edge auto-scroll remains
  unreachable behind the keyboard. This is a pre-existing edge, not introduced by the fixer.
- **Queue switch + IME:** the pill reads the activity frame value independently of the queue
  identity; followShellChrome and the dialog path are unchanged. No interaction defect found.

## QS-5 / PH-1 documentation status

The fixer's `fixer-review-fw2/DOCS_DELTA.md` at `b2bf629e` supplies the corrected wording:

- QS-5: saved order/tapped playback index are guaranteed; the live shuffled view follows the
  shuffle walk (AllSongs anchored at stored row 0; BelowCurrent prefix ends at the tapped/restored
  row); the Locate pill is the recovery.
- PH-1: the 36 dp leading column is the requested visual width, not the queue row's 48 dp handle
  box or the manager's 32/48 dp; the handle has no content description/TalkBack reorder action
  (pre-existing).

docs-fw2 owns applying these to `docs/FEATURES.md`, `docs/CODE_MAP.md`, `AGENTS.md` and the
ADR-082 amendment. No code change is requested for PH-1: the 36 dp visual column is preserved
per the user decision, and the TalkBack limitation is report-only.

## Gate status

- Fixer `openspec/changes/fixer-review-fw2/STATUS` is `DONE`; its tasks record a green
  `.orchestra/build-gate.ps1` and touched-file ktlint.
- This verification did not rerun builds or lint and did not use devices, per the read-only
  assignment. The coordinator owns the final lint/full4taskgate after docs-fw2 corrections.
- No app code, `.orchestra`, runtime/verify/results, PNG, hook or config file was edited by this
  review.

## Verdict

QS-1..QS-4 are **closed** at `b2bf629e`; the BelowCurrent boundary, per-switch epoch guard,
null-identity initialization and first-composition placement gate are correct. QS-2 retains one
Low hardening residual (epoch-checked reset). DR-1..DR-3 and PH-2 are unchanged, actionable
residuals of the full five-feature review. QS-5/PH-1 are docs/report-only. No new regression was
introduced by the fixer delta.
