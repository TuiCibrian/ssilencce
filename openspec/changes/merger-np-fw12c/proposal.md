# merger-np-fw12c — Now Playing cover + seek-cancel integration

## Why

The accepted `np-cover-seek-fw12c` patch must be integrated on top of the integrated
FGS + queue-menu + queue-repeat tree without losing inherited Play-again long-press, count-modal
and chip behavior, FGS fixes, queue menu changes or the queue-repeat fixes.

## What Changes

- Apply the complete existing `patches/np-cover-seek-fw12c.patch` inside this worktree
  (`git apply --3way`): larger view-sized Now Playing cover decode with high-res Deezer fallback,
  blur cache-key separation, shared Compose/View seek-cancel pill, removal of dead X buttons in
  Aurora, lock screen and mini player, new English strings and original np docs.
- Resolve the `AuroraPlayerScreen.kt` conflict: keep inherited `ScheduledRepeatStepperModal` and
  `ScheduledRepeatTarget` imports alongside `rememberSeekCancelState`, preserving both the
  Play-again long-press/count-modal/chip and the patch's `SeekCancelableSliderRow`/cancel-state
  seek row.
- Keep all other inherited tree changes untouched; no Room, version, docs or test edits.
