# DOCS_DELTA — docs-sync2-fw12g

Applied `openspec/changes/fixer-high-fw12g/DOCS_DELTA.md` to the maintained docs after
verifying each claim against the source tree. Docs-only; no source, resource, configuration,
version, README, metadata or translation edits; no Gradle/device use. No new ADR (count
remains 89).

## Docs edited

- `docs/FEATURES.md` — Song videos and GIFs bullet: translucency applied in text/shadow colors
  (no `graphicsLayer` alpha), geometry-based legacy landscape free area
  (`rightColumn`/`freeAreaOnly`, never-collapse band guard) and padded Expressive landscape
  host, full-width portrait/Aurora vs free-band legacy tap area, white `overVideo` legacy
  Navigation controls in light/dark themes, sheet drag lock scoped to scrollable over-video
  lyrics and re-applied on collapse/expand, plain-block safe-bottom/navigation-ribbon/50 dp
  hidden-bar reservation and short-text centering. Removed the legacy Default landscape known
  limitation statement.
- `docs/CODE_MAP.md` — VideoOverlayLyrics, VideoChromeAutoHide, PlayerViewModel,
  LyricsTopControls, InlineLyrics, AbsPlayerFragment, AbsSlidingMusicPanelActivity, Expressive
  player and `res/layout/` entries; fw12f/fw12g root-cause and verification sections; new
  "Fixer-high-fw12g corrections (H1-H4, M1-M2)" section with inherited proof and limits.
  Removed legacy landscape limitation wording (now recorded as resolved).
- `AGENTS.md` — `ui/component/base`, `player/`, `lyrics/`, `res/` bullets updated; legacy
  landscape limitation removed; Expressive landscape layout fix noted.
- `docs/agents/domain.md` — final ADR-080/ADR-087 fw12g summary replaced with the
  geometry-based legacy landscape/fixer summary.
- `docs/architecture/ADR-080-song-videos-and-edits-export.md` — status/summary extended with
  the fw12g fixer changes.
- `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` — status, decision
  paragraphs (shadow alpha-in-colors, measured placement/free-area/tap layer, plain-block
  bottom inset + short-text centering, `overVideo` white legacy Navigation controls, scoped
  and re-applied sheet drag lock), consequences summary and the H4/evidence paragraph replaced
  with resolved status + fixer proof + Expressive landscape layout crash fix; related list adds
  `fixer-high-fw12g`.

## Decisions

- Kept the existing "Honest limits" wording only for non-landscape limits (no physical POCO
  validation, Expressive landscape lyric placement covered by padded geometry + Default proof,
  plain fixtures used stored `LyricsEntity` text, reduced-motion via source path).
- Expressive landscape layout crash fix documented in ADR-087 H4 evidence, CODE_MAP
  (ExpressivePlayerFragment, layout, fixer section) and AGENTS.md res bullet as requested.

## Verification

- Docs-only source verification (no build/device by this role): `VideoChromeAutoHide.kt`
  (`SIDE_COLUMN_MIN_RIGHT_FRACTION 0.85f`, `SIDE_COLUMN_MIN_FREE_WIDTH_FRACTION 0.15f`,
  `rightColumn`/`freeAreaOnly`), `PlayerViewModel.kt` (`VideoLyricsControlsBounds.freeAreaOnly =
  false`), `VideoOverlayLyrics.kt` (`LYRIC_TAP_MIN_HEIGHT 160.dp`,
  `HIDDEN_VIDEO_BAR_RESERVED_HEIGHT 50.dp`, `tapLeftPx`/`tapWidthDp`, `bottomInsetPx`,
  `PlainVideoLyrics` 160 dp `heightIn` Box with `contentAlignment = Center`, `VideoLyricLine`
  alpha in colors, `VideoNavigationLayout` `overVideo = true`), `LyricsTopControls.kt`
  (`overVideo`), `AbsPlayerFragment.kt` (`videoOverlayHost(root)` resolves
  `R.id.insetsConsumer`; sheet lock `active && scrollableLyrics`),
  `AbsSlidingMusicPanelActivity.kt` (`onPanelExpanded` uses `!videoLyricsSheetDragLocked`),
  `layout-land/fragment_expressive_player.xml` (constrained `insetsConsumer`, no landscape
  `actionGroup` `overflowMode="wrap"`).
- Proof receipts are inherited from `openspec/changes/fixer-high-fw12g/QA_REPORT.md`; no POCO
  validation is claimed.

## Root causes/decisions from fixer delta (for docs-sync record)

- H1 legacy landscape free-area geometry/tap confinement; H2 light-theme over-video Navigation
  tint; H3 alpha layer clipping translucent-line shadows; H4 Expressive landscape padded host +
  MaterialButtonGroup rotation crash layout fix; M1 sheet drag lock reset on panel callbacks
  and over-broad in one-line view; M2 plain-block hidden bottom inset / short-text centering.
