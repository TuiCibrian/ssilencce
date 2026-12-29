# docs-sync-fw12g tasks

- [x] Read `.orchestra\AGENT_PROTOCOL.md`, `.orchestra\BRIEF.md`,
      `.orchestra\FW12G_DOCS_EXTENSION.md`, both fw12g `DOCS_DELTA.md`/`QA_REPORT.md` records
      (`np-video-lyrics-v2-fw12g`, `np-video-pause-fw12g`), `patches/np-video-pause-fw12g.patch`
      and the maintained docs.
- [x] Reconcile the integrated current parent `_integration12` source (commit `6cfae158`) for
      both features: `VideoOverlayLyrics.kt` (one-line/plain/Navigation, unclipped shadow,
      navigation top inset/fade/anchor compensation, shared button),
      `VideoHiddenControls.kt` (`VideoPlaybackToggleButton`, `VideoHiddenBottomBar`),
      `AbsPlayerFragment.kt` (shared hidden bottom bar, gating, insets, fade, tap-catcher-only
      legacy overlay), `AuroraPlayerScreen.kt` (tap-catcher-only hidden branch),
      `VideoChromeAutoHide.kt`, `InlineLyrics.kt`, `InlineLyricsFullscreen.kt`,
      `LyricsTopControls.kt`, `InlineLyricsFullscreen.kt`, `AbsSlidingMusicPanelActivity.kt`,
      `PlayerViewModel.kt`, `res/values/strings.xml` (no new strings for second feature; four
      fw12f navigation strings remain, four fw12e dead keys removed).
- [x] Update `docs/FEATURES.md` Song videos bullet for both features (one-line synced view,
      silent gaps/intro, unclipped double shadow, measured free-band/screen-center placement,
      lyric-area tap to Navigation, shared top-right Navigation controls, navigation list top
      inset/fade/anchor compensation, persistent show/hide-lyrics button, persistent
      hidden-state bottom-left play/pause with title only when lyrics are off and first-tap
      priority, plain lyrics block, removed fullscreen-video lyrics surface, known legacy
      Default landscape lyric limitation while hidden playback bar works).
- [x] Update `docs/CODE_MAP.md` canonical/updated entries, the light video-lyrics UI section,
      the fw12f section, the fw12g section and the new second-feature subsection (new
      `VideoHiddenControls.kt` entry, root causes, integrated updates, inherited build/device
      evidence and honest proof limits); remove stale fw12f reading/karaoke/fullscreen-overlay
      and old hidden title/progress-only wording.
- [x] Update `AGENTS.md` condensed code map bullets (`ui/component/base`, `player/`,
      `player/aurora/`, `lyrics/`) for both features.
- [x] Update existing ADR-080, ADR-087 and `docs/agents/domain.md` notes for both features; no
      new ADR (count remains 89).
- [x] Record inherited QA evidence, build receipts and limitations honestly (legacy Default
      landscape one-line lyric inherited undrawn/1 px allowance queued for focused wave review
      and not claimed passed; reduced-motion via source path; no physical POCO validation).
- [x] One focused docs self-review (only docs + this openspec change; no source, resource,
      config, version, test, README, metadata, contributor or translation edits; no
      device/emulator or app rebuild by this docs role).
- [x] Write `DOCS_DELTA.md` and final `STATUS` (`DONE`).
