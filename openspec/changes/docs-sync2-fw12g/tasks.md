# docs-sync2-fw12g tasks

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`,
      `openspec/changes/fixer-high-fw12g/{DOCS_DELTA.md,QA_REPORT.md}` and the maintained docs.
- [x] Verify claims against source: `LegacyVideoChromeController.updateControlsBounds`
      geometry/`freeAreaOnly`, `VideoLyricsControlsBounds.freeAreaOnly`,
      `rememberVideoLyricsPlacement`/`PlainVideoLyrics`/`VideoLyricLine`/`VideoNavigationLayout`,
      `LyricsTopControls.overVideo`, `AbsPlayerFragment.videoOverlayHost` +
      scoped sheet drag lock, `AbsSlidingMusicPanelActivity.onPanelExpanded` lock re-apply,
      `layout-land/fragment_expressive_player.xml` constrained `insetsConsumer` and removed
      landscape `actionGroup` wrap overflow.
- [x] Update `docs/FEATURES.md` Song videos bullet (all listed stale sentences, remove legacy
      landscape limitation).
- [x] Update `docs/CODE_MAP.md` listed entries, fw12f/fw12g sections, Expressive layout crash
      fix, and add fixer-high-fw12g corrections/proof; remove legacy landscape limitation.
- [x] Update `AGENTS.md` condensed code map bullets and remove legacy landscape limitation.
- [x] Update `docs/agents/domain.md` fw12g summary (remove legacy landscape limitation).
- [x] Update `docs/architecture/ADR-080-song-videos-and-edits-export.md` summary and
      `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` decisions/consequences/
      evidence (resolved status + fixer proof + Expressive layout crash fix); no new ADR.
- [x] One focused docs self-review (only the six maintained docs + this openspec change; no
      source/resource/config/version/README/metadata/translation edits; no Gradle/device).
- [x] Write DOCS_DELTA.md and STATUS.
