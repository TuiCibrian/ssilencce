# Documentation delta for queue-switch-artifact-fw3

Apply after merging. Do not copy this file itself into the docs.

## CORRECTION (fw3 QA-1 runtime failure, 2026-12-10 — supersedes the root cause below)

QA-1 on the fw3 build (APK SHA256 `68D99500…`, tree `87d09a8`) **disproves**
root-cause claim 1 below. The white curve persisted on all four browse switches
despite the pre-layout reset and the fade-window overscroll suppression — the
fix targeted the wrong drawing source. Counterevidence:

- SW3 switched **from the top** (no beyond-the-end position) and still drew the
  ring, which the overscroll theory requires a scroll-back delta for.
- The artifact is a **complete rotating circle** (right-side arc → near-full
  ring with a moving gap, ~460 px diameter in the 540×1200 recordings, centred
  in the list area), not an arc at the list edge; stretch overscroll draws at
  the edge and does not rotate continuously with a moving gap.
- Measured bbox: 454 px wide, left edge at 8 dp + 24 dp — exactly the
  `AuroraLoadingIndicator(modifier = Modifier.fillMaxWidth().padding(24.dp))`
  canvas in `QueueScreen.kt` (Aurora branch, item `aurora_empty_queue`) after
  `Modifier.size(32.dp)` coercion into the `fillMaxWidth` min-constraints, with
  Material3 deriving the arc diameter from canvas width. The true fix is in
  `openspec/changes/fixer-queue-artifact-fw3/` (centred bounded `Box`).

The fw3 code below (pre-layout reset + `withoutVisualEffect()` during the fade)
is **retained** as genuine defence against a real stretch arc during switch
timeline rebuilds (incl. Resume activation), but it is no longer claimed as the
removal of the reported white curve. The FEATURES/CODE_MAP/AGENTS/ADR-082
bullets below therefore still describe retained code; only the causal claim is
retracted. SW4's wrong-list flash on Resume (no white ring) is a separate
live-queue publication lag, retained as an observation and not fixed by fw3 or
its correction.

## Root cause (fw3 requirement)

The white curved line on a shown-queue change is the Android 12+ stretch
overscroll arc, fired by the list replacement itself — in check order:

1. **Overscroll stretch from replacement while scrolled — RETRACTED** (see the
   correction above; retained below only as preserved history).
   `listState` keeps its deep scroll position while the item count is replaced
   (shorter queue, or the loading-only state while a saved queue loads). The
   lazy measure policy then treats the position as beyond-the-end, springs the
   correction back (`scrollBackAmount` via `LazyLayoutScrollDeltaBetweenPasses`)
   and feeds that delta to the overscroll effect, which draws the curved arc
   at the edge. fw2's `scrollToItem(0)` ran in a `LaunchedEffect`, i.e. after
   the first measure/draw of the new content, so the arc was already drawing
   while the 140 ms fade brought it back in. IME/animation timing, not drag.
2. **Scrollbar thumb — ruled out.** `LazyColumnScrollbar` draws a straight
   segment on the right edge that follows the position instantly; it cannot
   form a curve across the list.
3. **Drag/auto-scroll edge indicator (`QueueReorderDrag`) — ruled out.** Pure
   index math with no drawing; no drag is active on a switch.
4. **Manager sheet / dropdown closing edge — ruled out.** The artifact also
   fires on Resume selected queue, where no sheet or menu closes. The
   activation path (whose shown-queue identity does not change) needed the
   visual suppression, which is why the fix covers the fade window generally
   and not only the identity-change reset.

## Fix (already implemented)

- `ui/screen/queue/QueueScreen.kt`: on a composition-derived shown-queue
  identity change, a guarded `SideEffect` calls
  `listState.requestScrollToItem(0)` before the new queue's first layout, so a
  switch never produces a beyond-the-end correction. The two post-frame
  `scrollToItem(0)` calls in the swap effects are removed.
- Same file: the `LazyColumn` overscroll effect is wrapped with
  `withoutVisualEffect()` (remembered on `queueSwapAnimating`) while a swap or
  browsed-queue activation fade runs. Scroll events are still handled; only
  the stretch/glow drawing is suppressed. Normal user overscroll outside a
  switch is unchanged. Drag, swipe, auto-scroll, search restore and the fw2
  fade/auto-locate guard are untouched.

## docs/FEATURES.md

- Queue screen bullet: after
  `uses one 140 ms list fade (the AuroraMotion content-swap token) with no slide, no per-row placement animation and no auto-locate scroll,`
  add:
  `the reset to the top happens before the new queue's first layout and the overscroll effect does not draw during the fade, so switching queues never shows the platform stretch/glow arc (the user's own overscroll outside a switch is unchanged),`

## docs/CODE_MAP.md

- `ui/screen/queue/QueueScreen.kt` Responsibilities: after
  `resets the list to the top without an animated scroll,`
  add:
  `resets via a guarded pre-layout requestScrollToItem(0) in SideEffect (before the new queue's first measure, so no beyond-the-end scroll-back delta reaches the overscroll effect) and passes the platform overscroll effect through withoutVisualEffect() while queueSwapAnimating, covering browsed-queue activation whose identity does not change;`

## AGENTS.md

- Repository Code Map `ui/` queue bullet: after
  `a shown-queue change is one 140 ms list fade with no row placement animation or auto-scroll,`
  add:
  `the top reset is pre-layout and overscroll drawing is suppressed during the fade so a switch cannot draw the stretch arc,`

## docs/MISSING_FEATURES.md

No change: polish of an existing queue-screen feature, not a new or removed gap.

## ADR-082 (amendment)

- In **Consequences**, extend the fw2 bullet
  (`A shown-queue change is presented with one short list fade; ... or fling the freshly shown list.`)
  with:
  `The top reset is issued before the new queue's first layout and the overscroll visual is suppressed during the fade, because a post-layout reset let the lazy beyond-the-end correction draw the Android 12+ stretch arc. (Correction: this was not the white curve reported after fw2 — QA-1 proved that was the full-width loading indicator; see fixer-queue-artifact-fw3.)`

## Decisions

- **Prevention + suppression, both local to `QueueScreen`.** The pre-layout
  reset removes the beyond-the-end delta for identity switches
  (dropdown/manager/browse/external chain); `withoutVisualEffect()` during
  `queueSwapAnimating` also covers Resume activation and any transient
  timeline rebuild, whose identity is unchanged and whose list position fw2
  deliberately keeps.
- **Normal overscroll untouched.** The wrapped effect still handles scroll
  events; suppression lasts only for the ~140 ms fade window.
- **No new state beyond screen-local remembers** (last reset identity +
  remembered wrapped effect). No Room, preference, string or version change.
- **Acceptance note.** Frame-by-frame verification of five switches (dropdown,
  manager, Resume; short/long queues; scrolled/at top) is a QA step on the POCO
  or emulator; this worker change is compile-gate verified only, per protocol.
