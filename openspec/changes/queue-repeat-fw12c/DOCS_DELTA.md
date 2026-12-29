# Docs delta — queue-repeat-fw12c

Worker: `queue-repeat-fw12c`. No docs files were edited in this worktree (per protocol); apply the
bullets below with the docs-sync agent. Room stays v12; no schema change; no ADR needed.

## Root causes

1. **Badge clipped / off-corner.** The badge was aligned to the cover's top-end and offset only
   `7 dp` on X, so it sat inside the corner instead of centred on it. It was also a child of the
   row's Material 3 `Surface`, whose `.clip(shape)` clipped the part extending above the row
   (especially in the 48 dp Aurora row). The badge is now 30 dp, uses an 82 % black fill (white
   digits remain above AA contrast on any cover), 11–12 sp digits and is offset by half its size
   on X and negative half on Y (centred on the cover's top-right corner, half outside both edges).
   Queue rows use `QueueRowSurface` (shape/background/border/shadow/content colour, no child clip),
   so the badge draws outside the cover/row clip with the row height unchanged.
2. **Exact count UX.** Tapping Play again only added +1 up to 99. `PlayAgainStore.setCount` and
   `PlayerViewModel.setScheduledRepeats` set an exact 0..99 count; the new centred Aurora modal
   `ScheduledRepeatStepperModal` exposes a `− [n] +` stepper, quick chips 1/2/3/5/10, Remove all,
   Cancel and Confirm, with content descriptions and a labelled value. It opens on long-press of
   the Play again action (queue row overflow in Aurora and classic, and the Now Playing chip/Aurora
   overflow action); normal tap keeps +1 (the Now Playing chip keeps its remove-one/all menu on
   tap).
3. **Next consumed a repeat on manual crossfade skip.** Normal manual Next transitions with
   `MEDIA_ITEM_TRANSITION_REASON_SEEK`, which was already ignored, but a crossfade manual-skip
   commit is reported as AUTO (`crossfadeCommitMediaId`) and `endedNaturally` was inferred from the
   last sampled position; pressing Next near the track end (or with a stale/zero duration sample)
   could therefore be treated as a natural end and consume a pending repeat. `CrossfadeController`
   now records whether the in-flight crossfade was started by an explicit Next (`isManualSkip`),
   and `PlaybackService` treats such a commit as non-natural. Previous/seek/explicit stop semantics
   and the Cast no-consume guard are unchanged.

## docs/FEATURES.md

In the **Queue screen** bullet (section 5), replace the sentence:

> Queue rows show scheduled "Play again" counts in a 26 dp logo-style ring at the cover's top-end corner (3 dp white stroke on a 72 % black translucent fill, overlapping outward), with tabular digits centred on both axes and `9+` above nine; the Now Playing chip is unchanged.

with:

> Queue rows show scheduled "Play again" counts in a 30 dp logo-style ring centred on the cover's top-right corner (half outside both edges, 3 dp white stroke on an 82 % black fill, 11–12 sp tabular digits, `9+` above nine); the unclipped row surface lets the ring draw outside the cover/row clip without changing row height, in both Aurora and classic rows.

Replace the **Play again (scheduled repeats)** bullet (section 5) with:

> - **Play again (scheduled repeats)** - The queue row overflow menu (Aurora and classic) and the Now Playing overflow menu add one scheduled repeat to that row ("Play again"); pressing it again increments the counter (max 99) and never duplicates a queue row. Long-pressing the Play again action (queue row overflow item in Aurora/classic, and the Now Playing chip or Aurora overflow action) opens a small centred Aurora modal with a `− [n] +` stepper (0..99), quick count chips 1/2/3/5/10, Remove all, Cancel and Confirm; Confirm sets the exact count for that row (0 removes it) with accessible labels. While repeats are pending the row thumbnail shows the 30 dp numeric ring centred on the cover's top-right corner, and Now Playing shows a glass chip under the artist with "Plays N more times"; tapping the chip removes one repeat or all of them. Counters are queue-local (keyed by named queue + media id, stored in a JSON preference), survive restarts, are included in the named-queue backup entry and the Settings backup, and are dropped when the queue is deleted/evicted, the row/file is removed or the queue content is replaced. One counter is consumed at the real end of the item (automatic end, repeat transition or queue end) and the same item restarts immediately, so shuffle and randomize keep working without adding timeline rows. Pressing Next (UI, notification or headset) moves to the next song without consuming a pending repeat, including an explicit crossfade manual skip; Previous, seek and explicit stop requests (sleep timer, stop after this song, stop position, load-next-and-pause) keep priority over a scheduled repeat; Cast playback does not consume counters (they stay for local playback).

Replace the **Play again chip** bullet (section 7) with:

> - **Play again chip** - When the current row has scheduled repeats, the Aurora Now Playing metadata shows a glass chip under the artist ("Plays N more times"). Tapping it opens Remove one repeat (when more than one is pending) and Remove all repeats; long-pressing it opens the exact-count stepper modal. The counter badge on the queue row thumbnail uses the same value. The Now Playing overflow also offers Play again, which adds one repeat to the current queue row; long-pressing that action opens the same stepper modal. Legacy player styles keep the overflow action (+1 on tap; their platform PopupMenu has no long-press hook) and the queue badge; the chip is part of the Compose Aurora chrome.

## docs/MISSING_FEATURES.md

No change needed. No missing-feature bullet is affected.

## docs/CODE_MAP.md

Add a new entry in the `ui/component/compose/playagain/` group, after
`ScheduledRepeatIndicators.kt`:

- `ui/component/compose/playagain/ScheduledRepeatStepperModal.kt` — Compose exact-count editor for scheduled repeats.
  - **Purpose:** Let the user set the exact "Play again" count of one queue row without repeated +1 taps.
  - **Responsibilities:** `ScheduledRepeatTarget(mediaId, title, initialCount)`; centred `AuroraModal` with a `− [n] +` stepper clamped to 0..99, quick chips 1/2/3/5/10, Remove all, Cancel/Confirm and accessibility descriptions for every control and the current value.
  - **Inputs:** target row, `onConfirm(count)`, `onDismissRequest`.
  - **Outputs:** Compose modal UI.
  - **Dependencies:** Compose Material 3, `AuroraModal`, `AuroraIconButton`, `AuroraDesign`, `PlayAgainStore.MAX_REPEATS`, play-again strings.
  - **Consumed by:** `QueueScreen`, `AuroraPlayerScreen`.
  - **Related files:** `ScheduledRepeatIndicators.kt`, `PlayAgainStore.kt`, `PlayerViewModel.kt`.

Add a new entry in the `ui/component/compose/menu/` group, after `MenuItem.kt`:

- `ui/component/compose/menu/MenuItemLongPress.kt` — Dropdown menu row with tap and long-press callbacks.
  - **Purpose:** Support a secondary long-press action on a dropdown menu row (Play again exact-count editor).
  - **Responsibilities:** `LongPressMenuItem` row with Material 3 menu sizing, optional icon, dangerous colour, disabled state, `combinedClickable` tap/long-click callbacks and an optional long-click accessibility label.
  - **Inputs:** text, icon, showIcon, dangerous, enabled, onClick, onLongClick, onLongClickLabel.
  - **Outputs:** Compose menu row.
  - **Dependencies:** Compose Foundation/Material 3.
  - **Consumed by:** `OverflowMenu` (classic queue row menu), `QueueScreen` (Aurora queue row menu), `AuroraPlayerScreen` (Now Playing overflow).
  - **Related files:** `MenuItem.kt`, `OverflowMenu.kt`.

Update existing entries:

- `data/local/repository/PlayAgainStore.kt` — append to Responsibilities: `setCount` sets an exact 0..99 count (0 removes the row, absent queues are not created). Append to Notes: exact counts still consume only at a natural end.
- `ui/component/compose/playagain/ScheduledRepeatIndicators.kt` — update Responsibilities: `ScheduledRepeatBadge` is a 30 dp ring with a 3 dp white stroke on an 82 % black fill, 11–12 sp tabular digits and `9+` above nine, centred on the cover corner by the caller; `ScheduledRepeatChip` adds `onLongClick` for the exact-count modal while tap keeps the remove-one/all dropdown. Update Notes: `ScheduledRepeatBadgeSize` is the shared badge diameter used for outward-centre offsets.
- `ui/component/compose/menu/MenuItem.kt` — add `onLongClick` to `MenuItem.Button.DropDown` (null default).
- `ui/component/compose/menu/OverflowMenu.kt` — Notes: rows whose `DropDown.onLongClick` is set render through `LongPressMenuItem` (dismissing the menu on either action).
- `ui/screen/queue/QueueScreen.kt` — append to Responsibilities/Notes: `QueueRowSurface` renders the row shape/background/border/shadow/content colour without clipping children so the 30 dp repeat badge centred on the cover's top-right corner draws outside the cover/row clip while row height is unchanged; long-press on Play again in the Aurora/classic row overflow opens `ScheduledRepeatStepperModal` (`setScheduledRepeats` on Confirm), normal tap still adds +1.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — append to Notes: long-pressing the `ScheduledRepeatChip` or the overflow Play again action opens `ScheduledRepeatStepperModal`; tap behavior (chip dropdown / overflow +1) is unchanged.
- `ui/screen/player/PlayerViewModel.kt` — append to Responsibilities: `setScheduledRepeats(mediaId, count)` sets the exact count in the active named queue through `PlayAgainStore.setCount`.
- `playback/crossfade/CrossfadeController.kt` — append to Responsibilities: tracks `isManualSkip` for the in-flight preload/fade/commit started by an explicit Next; reset on finish/abort.
- `playback/PlaybackService.kt` — append to Notes: a crossfade commit whose `CrossfadeController.isManualSkip` is true is never treated as a natural end, so pressing Next on a row with pending repeats (including a crossfade manual skip) does not consume a repeat; explicit stop, seek, previous and Cast no-consume behavior are unchanged.

## AGENTS.md (condensed Repository Code Map)

- `data/local/repository/` line: change `PlayAgainStore` parenthetical to `PlayAgainStore` (queue-id + media-id scheduled-repeat counters in a JSON preference, reactive flow, exact-count setter, consume at natural end, prune/copy/backup).
- `playback/PlaybackService.kt` line: change the scheduled-repeat sentence to: "Scheduled Play again counters are consumed at the real end of the row (auto/repeat transition or queue end) and the row restarts in place; an explicit Next (including a crossfade manual skip) never consumes a repeat; explicit stop requests win and Cast does not consume."
- `ui/component/compose/` line: change `playagain/ScheduledRepeatIndicators` parenthetical to `playagain/ScheduledRepeatIndicators` + `playagain/ScheduledRepeatStepperModal` (30 dp repeat ring centred on the cover corner and Now Playing chip; centred exact-count stepper modal with quick chips and Remove all); and add `menu/MenuItemLongPress` to the menus mention.
- `playback/crossfade/CrossfadeController` mention: add "records whether an in-flight crossfade was a manual Next skip so scheduled repeats are not consumed on that commit".
- `ui/screen/` queue description: change `scheduled-repeat 26 dp ring/Play again row action` to `scheduled-repeat 30 dp corner-centred ring/Play again row action with long-press exact-count stepper`.
- `ui/screen/` player description: add "long-press on the Play again chip/overflow action opens the exact-count stepper modal".
- `values/strings.xml` mention remains generic; no parenthetical needed.

## docs/agents/domain.md

No ADR count or reference change: no architectural decision; scheduled repeats remain queue-local JSON in preferences (ADR-076), UI additions use the shared Aurora modal, and the playback change is a local correctness fix inside `PlaybackService`/`CrossfadeController`.

## Decisions

- **Remove all** sets the modal draft to 0; Confirm applies the exact count (0 removes the row). Cancel discards. This keeps "Confirm sets the exact count for that row" true for every value including 0.
- **Now Playing chip tap** keeps today's remove-one/remove-all dropdown; long-press opens the stepper modal. Normal tap on Play again actions (queue row menu, Aurora overflow) keeps +1.
- **Legacy player overflow** uses a platform `PopupMenu`, which has no long-press callback; it keeps tap +1 and the queue-row (Aurora and classic) plus Aurora Now Playing chip/overflow expose the stepper. No legacy PopupMenu hack was added.
- **Badge size/contrast:** 30 dp ring (larger than the previous 26 dp), 3 dp white stroke, 82 % black fill, 11 sp for two-character labels and 12 sp for one digit (satisfies min 11 sp and AA contrast on any cover). Row height is unchanged; the row surface no longer clips children.
- **Manual Next correctness** is fixed at the crossfade manual-skip commit (the only path where a Next transition is reported as AUTO/REPEAT); normal manual Next already transitions with SEEK and is not consumed, so no new polling or playback state was added.
