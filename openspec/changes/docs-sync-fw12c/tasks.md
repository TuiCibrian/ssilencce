# Tasks — docs-sync-fw12c

- [x] Read .orchestra/AGENT_PROTOCOL.md, .orchestra/BRIEF.md and AGENTS.md.
- [x] Read every `*-fw12c` DOCS_DELTA (fgs-crash-fw12c, dl-fixes-fw12c,
      genre-split-fw12c, lyrics-lang-fw12c, np-cover-seek-fw12c,
      queue-drag-fw12c, queue-menu-fw12c, queue-repeat-fw12c,
      song-video-fw12c, tags-index-fw12c) plus the integrated merger/fixer and
      earlier unapplied run-12 fw2 deltas that feed them (merger-np-fw12c,
      fixer-review12, fixer-r8-12, artist-split-fw12b, lyrics-status-fw12b,
      dl-edit-fw12, dl-owned-fw12b, dl-pick-fw12b, dl-stuck-fw12, nav-fw12,
      merger-lyrics12b).
- [x] Verify the current integrated source for the new/changed files and
      contracts (ExtraTagsIndex, SafeMediaNotificationProvider, GenreSplitIndex,
      DownloadsReviewEdit, OwnedLibrary, YouTubeUrlParser, song-video modes,
      per-song translation languages/favorites, queue repeat/menu/compact-drag).
- [x] `docs/CODE_MAP.md`: add a run-12 fw2/fw3 section with per-file entries
      for all new files and updated-existing bullets for changed files; fix
      stale in-place entries (MusicSlider seek cancel, repeat badge, lyrics
      status TCON wording, multi-value defaults, cover sizing).
- [x] `docs/FEATURES.md`: update Playback modes, Lyrics translation/favorites,
      Multi-value tags (split genre/defaults), Tags, Sort-name search, Queue
      screen/drag/repeat/menu, Now Playing covers/seek-cancel/song-video
      display modes, custom tags in tag editors, background playback/quick
      search stability, Aurora navigation defaults, backup lyrics translations
      and the Downloads section (review/edit, destination, owned library,
      deadlines/reconciliation, failures, TPE1/TPE2/TCOM/TCON, TXXX status).
- [x] `AGENTS.md`: update the condensed Repository Code Map for all new files,
      changed behaviours, Preferences keys, Room v12 unchanged, ADR range 086.
- [x] `docs/agents/domain.md`: ADR count 85 -> 86, range ADR-001..ADR-086 and
      ADR-085/ADR-086/ADR-072 summaries.
- [x] Add `docs/architecture/ADR-086-extra-tags-index.md`; amend ADR-085 with
      run-12 fw2/fw3 download changes; amend ADR-072 with the fw3
      foreground-start/notification wrapper hardening.
- [x] Verify references (new paths exist, no stale Lyrics status/26 dp/TCON
      marker/default-off splitting wording) and run one focused diff review.
- [x] Run the two-slot three-flavor compile gate (docs-only worker; no Kotlin
      files touched).
- [x] Write DOCS_DELTA.md and STATUS (`DONE docs-sync-fw12c`).
