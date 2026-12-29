# Documentation delta for fixer-queue-artifact-fw3

Apply after merging. Do not copy this file itself into the docs.

## Root cause (proven; supersedes queue-switch-artifact-fw3's claim)

The giant white ring on browse switches (QA-1 FAIL on APK `68D99500…`, tree
`87d09a8`; frames SW1 `f0078–f0081`, SW2 `f0087–f0091`, SW3 `f0077–f0078`,
SW5 `f0112+`) is the queue loading indicator rendered at container size:

1. `QueueScreen.kt` (Aurora branch, LazyColumn item `aurora_empty_queue`)
   called `AuroraLoadingIndicator(modifier = Modifier.fillMaxWidth().padding(24.dp))`
   while `displayedQueueLoading` (header already shows the new queue name with
   `0 songs / 0:00`).
2. `fillMaxWidth()` propagates minWidth = maxWidth inward (reduced by the
   24 dp padding and the LazyColumn 8 dp start/end content padding).
   `AuroraLoadingIndicator` appends `.size(32.dp)` **after** the caller
   modifier, and `Modifier.size` coerces its desired size into the incoming
   constraints — so the canvas width becomes the full available width
   (screen width − 64 dp), while the height stays 32 dp.
3. Material3 `CircularProgressIndicator` draws `arcDimen = size.width −
   strokeWidth` as a square from the top-left, unclipped: a full-width circle
   (347 dp on a 411 dp screen) painting below the 32 dp canvas bounds.
   Indeterminate start-angle/sweep animation gives the right-side arc →
   near-full ring with a moving gap. Colour is `primary` (white in monochrome
   Aurora); stroke 2.5 dp matches the observed ~2.3 dp ring. Frame proof:
   bbox 454 px wide in the 540 px recordings, left edge at 8 dp + 24 dp.

Disproven fw3 claim: the stretch-overscroll arc. It persisted with fw3's
pre-layout reset + `withoutVisualEffect()` suppression live, fired on SW3
switched from the top (no beyond-the-end delta), and is a rotating full circle
centred in the list — not an edge arc. Retraction applied directly in
`openspec/changes/queue-switch-artifact-fw3/DOCS_DELTA.md` (history preserved).

## Fix (already implemented)

- `ui/screen/queue/QueueScreen.kt` only: the Aurora loading item now hosts
  `AuroraLoadingIndicator()` — with no sizing modifier — centred in a
  `Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Center)`, so
  it always measures its bounded 32 dp size. Everything else (fw2 fade,
  pre-layout top reset, fade-window overscroll suppression, header loading
  state) is unchanged. Compile gate + touched-file ktlint green.

## docs/FEATURES.md

- Queue screen bullet: no change required to the fw3 clause ("switching queues
  never shows the platform stretch/glow arc …") — the retained suppression
  keeps it true. Optionally append after that clause:
  `while a saved queue loads, the centred loading spinner stays at its bounded 32 dp size (no full-width ring),`

## docs/CODE_MAP.md

- `ui/screen/queue/QueueScreen.kt` Responsibilities: after
  `one scrolling Aurora surface for header, songs, empty state and footer.`
  add:
  `the Aurora loading item centres the bounded AuroraLoadingIndicator in a fillMaxWidth Box instead of passing fillMaxWidth() to the indicator itself (a fill modifier would coerce its size(32.dp) to full width and Material3 would draw a full-width ring).`

## AGENTS.md

- No change (condensed map already describes the queue surface; the loading
  item detail lives in CODE_MAP).

## docs/MISSING_FEATURES.md / ADRs

- No change. No new ADR: no architectural decision, a local modifier fix. The
  ADR-082 fw2/fw3 wording is corrected in the original fw3 DOCS_DELTA
  retraction, not here.

## Decisions

- **Call-site fix, not primitive hardening.** `AuroraLoadingIndicator` is used
  by 36 other call sites, none passing a fill modifier (verified); changing it
  to `requiredSize` would alter global state visuals for no observed need.
  The only `fillMaxWidth()` caller was this queue loading item. The non-Aurora
  call site (`Modifier.align(Center)` in a Box) never had the defect.
- **fw3 prevention/suppression retained.** The pre-layout reset and
  fade-window `withoutVisualEffect()` still guard against a genuine stretch
  arc during switch timeline rebuilds (incl. Resume activation, whose identity
  does not change); removing them was not needed for this fix and would widen
  the diff. Their causal claim for the reported curve is retracted (above).
- **SW4 Resume flash retained, not fixed.** QA-1 SW4 showed the outgoing active
  queue's rows briefly under the resumed queue's title (no white ring). Cause:
  activation flips `viewingActiveQueue` before the live `queueFlow` publishes
  the resumed timeline, so `displayQueue` momentarily still holds the previous
  active rows — a flow-publication lag, not the loading-indicator sizing
  defect (the loading item is not even shown on that path, hence no ring).
  Fixing it needs activation ownership gating beyond this brief's minimal
  scope; recorded here for a future focused fix. No queue contents/order or
  playback behaviour was changed by this correction.

