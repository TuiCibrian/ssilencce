# Docs delta - merger-feedback-fw12e

Worker: `merger-feedback-fw12e`. No maintained docs were edited (per protocol).

## Original feedback docs

This merger carries every original `feedback-placement-fw12e` change and its docs in
`openspec/changes/feedback-placement-fw12e/` (proposal, tasks, DOCS_DELTA, QA_REPORT, STATUS).
Apply that `DOCS_DELTA.md` for `docs/FEATURES.md`, `docs/CODE_MAP.md`, `AGENTS.md`,
`docs/MISSING_FEATURES.md` and the `docs/architecture/ADR-084-one-feedback-host.md` amendment.
Do not reapply the original feedback patch separately; it is already integrated here.

## Decisions and conflict resolutions

- `AbsPlayerFragment.kt` (known conflict): preserved inherited fullscreen-video backdrop
  exclusivity (`lyricsVideoBackdropExclusive`, `videoLyricsHiddenSiblings`,
  `updateVideoLyricsBackdropExclusive`, sibling visibility restore on destroy) and added the
  feedback patch's legacy bottom-chrome anchor (`findLegacyBottomChrome` /
  `attachViewFeedbackAnchor`, updated on show/hide and lyrics-fullscreen changes) plus the
  one-time balance hint as `AuroraFeedback.showAction`.
- `InlineLyricsFullscreen.kt` (known conflict): preserved the inherited fullscreen-video
  transparent overlay, soft top-bottom gradients, white lyrics, icon shadows and exclusive
  video-host chrome hiding; added `Modifier.feedbackBottomChromeAnchor()` to
  `FullscreenLyricsTransport` so feedback clears the transport block.
- `ProfileShareCardSheet.kt` (known conflict): preserved the inherited shared artist-image
  pipeline/current-song split artist rendering and added `feedbackBottomChromeAnchor()` to the
  bottom Share/Save action row.
- `ProfileRecapStory.kt` (extra conflict not listed in the brief): the patch's base lacked the
  inherited `loadRecapArtistBitmaps`/artist image state. Preserved the profile artist loading and
  inserted `AuroraFeedbackWindowHost(modifier = Modifier.matchParentSize(), useWindowBaseline = true)`
  as the last child of the story dialog's root Box.
- All other 39 patch paths applied cleanly. The diff vs `.orchestra/PATCH_BASE` contains exactly
  the 43 feedback patch paths (no unrelated/inherited edits); inherited features remain intact.
- Build gate: first three-task run compiled github and fdroid but the parallel playstore Kotlin
  compiler hit Java heap OOM; rerunning the same three tasks through the shared gate succeeded
  green with configuration cache reused (1 executed, 68 up-to-date). Gate's built-in
  `gradlew --stop` ran under the slot; no manual stop was run.
- No additional maintained-doc deltas from this merger beyond the original feedback DOCS_DELTA.
