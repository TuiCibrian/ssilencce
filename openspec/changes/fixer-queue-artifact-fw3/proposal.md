# Queue browse switch: remove the giant white ring (fix wave 3 correction)

## Why

QA-1 on the fw3 build (APK SHA256 `68D99500…`, integration tree `87d09a8`)
FAILED: on every browse switch (Queue screen → title chevron → another queue in
the Queues sheet) the header briefly reads `0 songs / 0:00` and the empty list
area draws a giant thin white circular ring (~460 px in the 540×1200 recordings,
first a right-side arc, then a near-full ring with a moving gap, 90–300 ms)
before the rows fade in. The first fw3 fix (pre-layout scroll reset + overscroll
visual suppression) targeted the Android 12+ stretch arc and did NOT remove it;
its "CONFIRMED" overscroll root cause is retracted (full proof in DOCS_DELTA.md).

Actual drawing source, proven from exact code + frame geometry:
`QueueScreen.kt` (Aurora branch, LazyColumn item `aurora_empty_queue`) calls
`AuroraLoadingIndicator(modifier = Modifier.fillMaxWidth().padding(24.dp))`
while `displayedQueueLoading` is true. `fillMaxWidth()` propagates
minWidth = maxWidth inward; `AuroraLoadingIndicator` appends `.size(32.dp)`
after the caller modifier, and `Modifier.size` coerces the desired 32 dp into
the incoming constraints, so the width becomes the full available width minus
the 24 dp padding (and minus the LazyColumn 8 dp start/end content padding).
Material3's `CircularProgressIndicator` then draws its arc with diameter
derived from canvas width only (`arcDimen = size.width - strokeWidth`), square
from the top-left and unclipped, yielding a full-width rotating white ring
(primary colour in monochrome Aurora, 2.5 dp stroke) that paints far below the
32 dp-high canvas bounds. Frame measurements match exactly: bbox 454 px wide
in the 540 px recordings (= screen width − 64 dp), left edge at 8 dp + 24 dp.

## What Changes

- `ui/screen/queue/QueueScreen.kt` only: host the Aurora loading indicator in a
  centered `Box(Modifier.fillMaxWidth().padding(24.dp))` and pass it no sizing
  modifier, so it always measures its intended bounded 32 dp size. The loading
  state itself (existing `AuroraLoadingIndicator`), the `0 songs / 0:00` header
  placeholder, the fw2 140 ms fade, the pre-layout top reset and the fade-window
  overscroll suppression are all unchanged.
- Retract the disproven overscroll root-cause claim in
  `openspec/changes/queue-switch-artifact-fw3/DOCS_DELTA.md` (history preserved,
  QA counterevidence cited); the retained fw3 code is re-justified as genuine
  stretch-arc defence, not as the fix for the reported white curve.
- SW4 Resume wrong-list flash (no white ring) is retained as an observation
  only: it is a live-queue flow publication lag on activation, not caused by
  the loading-indicator sizing defect, and is not fixed here.

## Out of scope

- No change to `AuroraLoadingIndicator` (36 other call sites unchanged), no
  queue/order/playback redesign, no Room/preference/string/version changes, no
  new animation work.

