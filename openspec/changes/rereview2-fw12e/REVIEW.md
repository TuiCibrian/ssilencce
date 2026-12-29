# REVIEW — rereview2-fw12e (RUN 12 fw12e tiny re-review of fixer-h1-legacy)

- **Reviewer:** `rereview2-fw12e` (read-only; no source edits, no device, no subagents,
  no build/lint run by this reviewer).
- **Brief:** check only
  `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoBackgroundHost.kt`
  changes from `fixer-h1-legacy-fw12e`: legacy bottom band anchored to the measured
  controls top in every legacy style portrait/landscape (FullCover landscape included),
  WCAG AA math on a white frame, centre still transparent (3A), no per-frame work/leaks
  of listeners, Aurora untouched.
- **Prior state:** `rereview-fw12e/REVIEW.md` (VERDICT: FAIL) left a single remaining H1
  blocker in legacy FullCover landscape; M1, L1 and L2 were closed.
- **Fixer records read:** `fixer-h1-legacy-fw12e/{proposal,tasks,DOCS_DELTA,STATUS}`
  (STATUS `DONE fixer-h1-legacy-fw12e`; DOCS_DELTA records the landscape side-column
  decision and the code-map update).
- **Fixer delta:** `git diff --no-index` between the `rereview-fw12e` worktree and this
  tree under `ui/screen/player` shows only `SongVideoBackgroundHost.kt`
  (+154/−4 lines). Aurora files (`AuroraSongVideoScrim.kt`, `AuroraPlayerScreen.kt`) and
  `CoverPagerFragment.kt` are byte-identical; the harvest log
  (`fw12e-harvest-h1-director.log`) lists the patch as that one source file + the four
  fixer openspec records. Build evidence from the fixer gate log
  `fixer-h1-legacy-fw12e.log`: `BUILD SUCCESSFUL in 6m 58s`, `:app:lintGithubDebug`
  executed, `compileGithubDebugKotlin` executed with `compileFdroidDebugKotlin` /
  `compilePlaystoreDebugKotlin` accounted for up-to-date in the shared gate.

## VERDICT: PASS

The remaining H1 blocker is closed. The legacy FullCover landscape control block
(`playbackControlsContainer`, including its top title/artist/favorite/menu row) is now
covered by the anchored bottom band at 0.88–0.94 black-equivalent alpha, and every other
legacy style/orientation keeps AA coverage (anchored bottom band in portrait for all
styles; right-side band at ≥0.90 in landscape for the side-column styles; compact full
gradient for Peek). Centre transparency (3A), listener lifecycle/per-frame behaviour and
Aurora isolation are preserved.

---

## 1. Legacy bottom band anchored to measured controls top — PASS

### What the fixer added (all in `SongVideoBackgroundHost.kt`)

- `attachAnchorListeners()` (lines 112–133) registers one `View.OnLayoutChangeListener` on
  `root`, the scrim and every present candidate id:
  `playbackControlsContainer`, `playbackControlsFragment`, `actionContainer`,
  `bottomActionContainer`, `actionGroup`, `titleContainer`. It is a no-op when there is no
  scrim (Aurora), for `compactScrim` (Peek), when already attached (`anchorListener !=
  null`) or when the host is not attached; it calls `updateControlsAnchor()` once.
- `updateControlsAnchor()` (145–163) skips the update while detached (`scrim
  .isAttachedToWindow`), takes the minimum top among candidate views that are
  `isShown` with non-zero size, expressed in scrim-local coordinates via
  `getLocationInWindow` (scrim location subtracted), and passes it to
  `SongVideoScrimView.setControlsTop`.
- `setControlsTop` (258–269) clamps to ≥0, ignores non-finite input, returns when the
  change is < 0.5 px or both old/new are null, otherwise stores the top, rebuilds all
  shaders and invalidates once.
- `rebuildShaders` (294–309) builds `anchoredShader = buildAnchoredBottomShader(anchor, h)`
  when not compact and an anchor exists. `onDraw` (311–352) draws it instead of the fixed
  ramp when `!sideOnly` (`sideOnly = sideControls && w > h`) and an anchor exists;
  otherwise falls back to the existing fixed ramp (anchor not yet measured) or the side
  band path.
- `buildAnchoredBottomShader` (371–409): `start = anchoredStart(anchor, h) = (anchor −
  40 dp) clamped to [0, h]`; gradient stops `0 → 0.88 at anchor → 0.94 at h` (degenerate
  two-stop `.88 → .94` when the solid fraction collapses to 0 or 1). The rect drawn is
  `[anchoredStart(anchor, h), h]`.
- `detachAnchorListeners()` (135–143) removes the listener from every recorded view,
  clears the list and `anchorListener`, and resets `scrim.setControlsTop(null)`.
  `releaseAndHide()` calls it before detaching the host (line 96). `show()` calls
  `attachAnchorListeners()` after `attachIfNeeded()` (lines 67–68).

### Coverage per legacy style / orientation (verified against the actual layouts)

Candidate ids exist and are visible in every non-compact legacy player, and
`root.findViewById` reaches controls inside the nested controls `FragmentContainerView`
(root is the style fragment's view; for Gradient the host parent is `colorBackground`
inside that root, and scrim/candidate location subtraction removes any parent offset).

**Portrait (all legacy styles — `sideOnly` false, anchored bottom band drawn):**

| Style | Topmost candidate / measured anchor | Typical fraction | Result |
|---|---|---|---|
| Default | `playbackControlsFragment` (top = cover bottom, 16 dp + 50 % height) | ≈0.52–0.55 h | 0.88 from its top; 40 dp fade above |
| Plain | `playbackControlsFragment` (below cover, cover 45 % height under title/text) | ≈0.48–0.60 h | same |
| Gradient | `playbackControlsFragment` / `titleContainer` (controls wrap_content above `bottomActionContainer`) | ≈0.5–0.63 h | same |
| M3 | `playbackControlsFragment` (below toolbar + 50 % height cover) | ≈0.56–0.62 h | same |
| Expressive | `titleContainer` (title/artist/actions above controls) | ≈0.48–0.70 h | same; title block covered |
| FullCover | `playbackControlsContainer` (bottom 4:3 block; `titleContainer` shares its top) | ≈0.54–0.66 h | same |
| Peek | compact path returns before any anchor work; full compact gradient unchanged | — | unchanged |

**Landscape:**

- **FullCover (`sideControls = false`):** anchored bottom band is active. The
  `playbackControlsContainer` (land layout, bottom-anchored, `wrap_content` containing
  the wrap-content controls root) measures the full controls block; the top
  `titleContainer` shares its top edge, so the measured `anchor` is the top of the
  title/artist/favorite/menu row (the previous failing row at ≈0.34–0.40 h on a
  393–411 dp landscape height). At `y = anchor` the gradient alpha is 0.88 and rises to
  0.94 at the bottom; the 40 dp fade spans above the title row. This is the exact
  geometry the prior review identified as missing.
- **Default, Plain, Gradient, M3, Expressive (`sideControls = true`, `w > h`):**
  `sideOnly` is true, so the anchored bottom band is intentionally not drawn; the
  existing right-side band is kept (fade starts 40 dp before `coverEdge = h − 32 dp`,
  solid 0.90→0.95 from there). In these layouts every control (including title/actions
  and bottom toolbars) is constrained to start at/after the cover's right edge
  (`h − 32 dp` for 16 dp margin square covers, `h − 24 dp` for M3's 12 dp cover, i.e.
  8 dp inside the solid band). Skipping the anchored band here is correct: these
  `playbackControlsFragment` containers are top-constrained to the parent (`top = 0` or
  below the top title), so anchoring the full-width bottom band to them would turn it
  into a full-screen 0.88 scrim and violate 3A. The fixed bottom ramp also stays as
  before. This matches `fixer-h1-legacy-fw12e/DOCS_DELTA.md` "Decisions".
- **Peek:** compact gradient unchanged.

### Fallback and degenerate cases

- Before any layout/anchor is measured (`controlsTop == null`) `onDraw` draws the
  existing fixed bottom ramp, so there is no drawing gap on the first frame.
- Anchor located above the 40 dp fade margin clamps `start` to 0 while keeping the 0.88
  stop at the measured anchor; anchor at/above the scrim bottom yields a degenerate
  no-op/harmless gradient. Anchor is clamped to ≥0 in `setControlsTop`.
- `setSurfaceColor` and `onSizeChanged` both call `rebuildShaders`, so the anchored
  shader is rebuilt on theme/surface colour change and on rotation/new size.
- Initial `updateControlsAnchor()` may run before views are attached/laid out; the
  listeners on `root`, the scrim and candidate views re-run it at the end of the next
  layout traversal (root listener fires after all children are laid out).

## 2. WCAG AA math on a white frame — PASS

Colours use `surfaceColor` (default `Color.BLACK`; masked/scrim is the legacy dark
surface for legacy dark player chrome, same as the previously accepted ramps).

Anchored band (alpha = 0.88 at the measured controls top, rising to 0.94 at the band
bottom; `withAlpha` truncates `0.88 × 255 = 224`):
- Over pure white (#FFFFFF), black at alpha 0.8784 composites to sRGB ≈ 0.1216.
- Relative luminance `L = ((0.1216 + 0.055)/1.055)^2.4 ≈ 0.0137`.
- White text (L = 1.0): `(1.05)/(0.0137 + 0.05) ≈ 16.5:1` — AA 4.5:1 ✓.
- Muted secondary text `#A5A5A5` (L ≈ 0.376): `(0.376 + 0.05)/(0.0137 + 0.05) ≈ 6.7:1`
  — AA 4.5:1 ✓ (the prior review's threshold was alpha ≥ ≈0.77 for this colour; 0.88
  clears it).
- Icon buttons at white/`#A5A5A5` clear 3:1 ✓ (even 6.7:1 for muted icons).
- Toward the bottom alpha 0.94 → sRGB ≈ 0.063, luminance ≈ 0.0053, contrast improves
  further.
- Side band in landscape starts at 0.90 (≈7.1:1 for `#A5A5A5` over white);
  compact Peek is 0.88–0.94; top strip is 0.92→0.86 over the control-bearing top
  (≈6.3:1 for `#A5A5A5` at its lightest 0.86 stop).

The top control row sits exactly at `anchor`, where the anchored gradient stop is 0.88
(not on the fade), so FullCover landscape's title/artist/favorite/menu row clears AA on
a white frame; all lower controls are on ≥0.88.

## 3. Centre still transparent (decision 3A) — PASS

- The anchored band is only `[anchor − 40 dp, h]`; there is no full-panel draw. In every
  legacy portrait layout the control block top is at ≈0.48–0.70 h, so the centre/cover
  area above the 40 dp fade stays clear (only the top strip sits at the top).
- The 40 dp fade matches the accepted Aurora portrait behaviour (`0.88→0.94` from the
  measured bottom column top with a 40 dp fade above).
- In FullCover landscape the block genuinely occupies the lower ≈63–66 % of the height,
  so the anchored band necessarily covers from the fade above that block down; the top
  ≈25 % remains outside the solid band (top strip + fade), not a uniform scrim.
- `sideOnly` guard prevents the anchored band from becoming a full-screen scrim in
  side-column landscape layouts where the controls container spans from the top.
  Peek keeps its compact gradient; Aurora draws its own Compose scrims.
- Fallback fixed ramp / top strip / side band geometry otherwise unchanged from the
  previous pass.

## 4. No per-frame work / listener leaks — PASS

- All measurement runs from `View.OnLayoutChangeListener` callbacks only: no
  `onDraw` measuring, no `post`/`Choreographer`/handler polling, no `requestLayout` from
  the update path. `onDraw` uses the cached `anchoredShader` (only lazily builds it if
  null, which does not occur for valid height).
- `setControlsTop` short-circuits unchanged anchors (same null state or delta < 0.5 px),
  so an unchanged layout does not rebuild gradients or invalidate; real updates rebuild
  the shaders once and `invalidate()` once. Candidate listeners are on containers
  (`titleContainer`, controls containers/fragments), not per-frame progress text views.
- Attach is idempotent (`anchorListener != null` guard) and skipped for compact/Aurora;
  the recorded view list deduplicates by identity.
- `releaseAndHide()` always calls `detachAnchorListeners()` before its early return, and
  `CoverPagerFragment.onDestroyView` calls `releaseAndHide()`. Detach removes the
  listener from every recorded view, clears the list and clears `controlsTop`
  (triggering the shader reset). No static/global references, no retained listener
  after hide/destroy; a later `show()` re-registers cleanly because `anchorListener` was
  cleared.
- `updateControlsAnchor` is bounded: one `IntArray(2)` for the scrim plus one reused
  array for candidate locations, six `findViewById` lookups and up to six
  `getLocationInWindow` calls per layout pass. No allocation in `onDraw`.
- Only `detachAnchorListeners()` and `attachAnchorListeners()` touch listener state;
  both run on the main thread with the view lifecycle. No new blocking work.

## 5. Aurora untouched — PASS

- `AuroraSongVideoScrim.kt` and `AuroraPlayerScreen.kt` are unchanged versus the
  `rereview-fw12e` tree (byte-identical); `CoverPagerFragment.kt` is unchanged.
- Inside `SongVideoBackgroundHost`, Aurora constructs the host with `paintScrim = false`
  → `scrimView == null` → `SongVideoScrimView` is never instantiated, the new
  candidate-id array just sits unused, `attachAnchorListeners()` returns at
  `scrimView ?: return` before registering anything, `detachAnchorListeners()` returns
  at the null listener, and `onDraw`/`setControlsTop` (which live inside
  `SongVideoScrimView`) are never reached. Legacy control shadows stay behind the
  existing `paintScrim` guard. No Aurora behaviour or layout is affected.

## Evidence limits

- Source/layout/static review only. No emulator/device was operated, no APK was built or
  installed, and no measurements were invented. Contrast figures are computed from the
  gradient stops/alpha values; on-device pixel verification remains for QA.
- Build evidence is reused from the fixer's shared-gate log (`fixer-h1-legacy-fw12e.log`)
  and the harvest log, consistent with the report-only brief.
