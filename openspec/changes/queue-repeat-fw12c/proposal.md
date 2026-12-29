# queue-repeat-fw12c — Play again polish

## Why

User feedback from the POCO 2026-12-15 fix wave on scheduled "Play again" repeats:

1. The count ring on the queue-row cover sits inside the top-right corner instead of centred on
   the corner, is hard to read, and is clipped by the row/cover clip.
2. Setting an exact repeat count (0..99) from the queue row or Now Playing requires many +1 taps;
   long-press should open an Aurora centred stepper modal.
3. Pressing Next on a row with pending repeats must move to the next song without consuming a
   repeat (including a manual crossfade skip near the track end).

## What Changes

- `ScheduledRepeatBadge`: 30 dp ring (white 3 dp stroke on 82 % black, 11–12 sp digits, AA
  contrast) centred on the cover's top-right corner (half outside both edges). Queue rows use an
  unclipped row surface so the badge draws outside the cover/row clip while row height stays the
  same.
- `PlayAgainStore.setCount` + `PlayerViewModel.setScheduledRepeats` set an exact 0..99 count.
- New `ScheduledRepeatStepperModal` (Aurora centred modal) with `− [n] +` stepper (0..99), quick
  chips 1/2/3/5/10, Remove all, Confirm/Cancel and accessibility labels.
- Long-press on the Play again action (queue row overflow item in Aurora/classic and the Now
  Playing chip/Aurora overflow action) opens the stepper modal; normal tap keeps +1 (and the
  Now Playing chip keeps its remove-one/remove-all menu on tap).
- `CrossfadeController` exposes whether an in-flight crossfade was started by an explicit Next;
  `PlaybackService` treats a manual-skip crossfade commit as non-natural so the pending repeat is
  not consumed. Normal manual Next already transitions with SEEK and is not consumed.
