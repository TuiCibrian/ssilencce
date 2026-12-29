# docs-sync2-fw12g - Apply fixer-high-fw12g doc corrections + Expressive landscape crash fix

## Why

`fixer-high-fw12g` resolved the review-fw12g findings H1-H4 and M1-M2 (legacy landscape free-area
classification/tap confinement, white over-video Navigation controls in legacy light/dark themes,
translucent-line shadow clipping, Expressive landscape padded overlay host and its
MaterialButtonGroup rotation-crash layout fix, scoped/re-applied sheet drag lock, plain-block
bottom inset and short-text centering). The maintained docs still described the old legacy
Default landscape lyric limitation and stale over-video details. This docs-only pass applies
`openspec/changes/fixer-high-fw12g/DOCS_DELTA.md` after source verification.

## What Changes

- `docs/FEATURES.md` Song videos bullet: alpha-in-colors translucent shadows, geometry-based
  legacy landscape free area/tap band, padded Expressive landscape host, white over-video
  Navigation controls, scoped/re-applied sheet drag lock, plain-block bottom inset + short-text
  centering; remove the legacy landscape known-limitation statement.
- `docs/CODE_MAP.md`: update VideoOverlayLyrics/VideoChromeAutoHide/PlayerViewModel/
  LyricsTopControls/AbsPlayerFragment/AbsSlidingMusicPanelActivity/InlineLyrics/Expressive player
  and layout entries, the fw12f/fw12g sections and verification, add the fixer-high-fw12g
  corrections/proof section and the Expressive landscape layout crash fix.
- `AGENTS.md`: sync condense code-map bullets (`ui/component/base`, `player/`, `lyrics/`, `res/`)
  and remove the legacy landscape limitation.
- `docs/agents/domain.md`: replace the known-limitation summary with the geometry-based legacy
  landscape and fixer summary.
- `docs/architecture/ADR-080-song-videos-and-edits-export.md` and
  `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md`: apply the stale-sentence
  updates and replace the old honest-limit with resolved status/fixer proof (including the
  Expressive landscape layout crash fix); no new ADR (count remains 89).
- Docs-only: no source, resource, configuration, version, README, metadata or translation edits;
  no Gradle/device use.
