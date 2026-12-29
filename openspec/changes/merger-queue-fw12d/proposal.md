# merger-queue-fw12d

## Why

Integrate the complete `queue-order-switch-fw12d` patch (settled timeline binding,
pending gate, no departed or intermediate rows, loading/unshuffled bridge, browsed
view clearing, atomic special-shuffle command) onto the seeded compile-green
selection-shape tree (`e96fe7e5`, base `a8acb126`) while preserving both briefs.

## What Changes

- Applied the complete filtered `queue-order-switch-fw12d.patch` with `git apply --3way`:
  `NamedQueueBrowserEntry.kt`, `PlaybackService.kt`, `PlayerViewModel.kt`,
  `QueueScreen.kt`, `strings.xml` and the five `queue-order-switch-fw12d` protocol
  artifacts.
- Resolved the single `QueueScreen.kt` conflict (`selectionEnabled`) to
  `!activeTimelinePending && !queueLocked && queueQuery.isBlank()`: selection mode
  stays available on a shown non-active saved queue (tap toggle, Select all, Cancel,
  shared styling) and is disabled while the active timeline binding is pending, when
  row actions/drag/swipe/locate are gated too.
- Preserved all inherited selection-shape changes (configured corner radius, uniform
  margins/no height jump, shared selection/accent stroke, active-only block drag,
  selection clear on shown-queue change, legacy rounded selector) and all
  order-switch logic. No playback/shuffle order, repeat, drag/swipe or Locate
  semantics changed.
