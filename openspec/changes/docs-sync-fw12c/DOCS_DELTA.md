# DOCS_DELTA — docs-sync-fw12c (Run 12 fw12c final documentation pass)

This worker applied the reconciled fw12b/fw12c documentation directly to the
maintained docs (the brief assigns `docs/CODE_MAP.md`, `docs/FEATURES.md`,
`AGENTS.md`, `docs/agents/domain.md` and ADRs to this pass, overriding the
usual write-a-delta-for-a-later-agent rule). No feature source, version,
metadata, README, contributor, locale or test file was touched; no device or
emulator was used.

## Sources reconciled

- All ten `*-fw12c` deltas: `fgs-crash-fw12c`, `dl-fixes-fw12c`,
  `genre-split-fw12c`, `lyrics-lang-fw12c`, `np-cover-seek-fw12c`,
  `queue-drag-fw12c`, `queue-menu-fw12c`, `queue-repeat-fw12c`,
  `song-video-fw12c`, `tags-index-fw12c`.
- `merger-np-fw12c`, `fixer-review12`, `fixer-r8-12`.
- The earlier run-12 fw2 deltas already present in the integrated tree and
  needed for the exact final behavior: `artist-split-fw12b`,
  `lyrics-status-fw12b`/`merger-lyrics12b` (its TXXX/real-genre contract),
  `dl-edit-fw12`, `dl-owned-fw12b`, `dl-pick-fw12b`, `dl-stuck-fw12`,
  `nav-fw12`.

## Applied

- `docs/CODE_MAP.md` — appended a "2026-12 run12 fw2/fw3 additions and
  integration updates" section with:
  - contract additions (DownloadTrackMetadata/ReviewedField/provider genres/
    review/destination/owned fields, DownloadOutputPaths folder switches,
    DownloadManager presence/reconcile, YouTubeMusicMatcher cache reset,
    AudioStreamInfo.durationMs, LyricsStatus.tagValue/TXXX helpers,
    DownloadTagWriter.verify, custom-tag plan/verify/report/writer members).
  - full per-file entries for all new files: `CustomTagRules.kt`,
    `ExtraTagsReader.kt`, `ExtraTagsIndex.kt`, `TagsFragment/Screen/ViewModel`,
    `CustomTagEditorUi.kt`, `GenreSplitIndex.kt`,
    `LyricsFavoriteLanguagesDialog.kt`, `SongVideoDisplayMode.kt`,
    `SongVideoBackgroundHost.kt`, `AuroraSongVideoScrim.kt`,
    `SeekCancelPill.kt`, `SeekCancelPillOverlay.kt`,
    `ScheduledRepeatStepperModal.kt`, `MenuItemLongPress.kt`,
    `SafeMediaNotificationProvider.kt`, `DownloadsReviewEdit.kt`,
    `DownloadsLibraryPick.kt`, `DownloadsDraftSnapshot.kt`, `OwnedLibrary.kt`,
    `LibraryPickContract.kt`, `YouTubeUrlParser.kt` and
    `app/proguard-rules.pro`.
  - updated-existing entries for tags/sort search/genre split/translation
    favorites/queue repeat+menu+compact drag/player seek+art/song-video/
    foreground-start/downloads fw2+fw3 (including fixer-review12 hardening,
    presence map, Error completion, tag conventions, R8 rules and manifests).
  - in-place stale-entry corrections: MusicSlider seek-cancel pill,
    ScheduledRepeatIndicators 30 dp ring, LyricsStatus TXXX mapping,
    Id3DownloadTagWriter TPE1/TPE2/TCOM/TCON + TXXX, DownloadTagWriter.verify,
    MediaImage size resolver, AudioCoverFetcher cover_xl, QueueScreen menu
    actions, WorkDownloadManager Error/Done wording.
  - note that temporary `LyricsStatusIndexStore.kt`/`ui/screen/lyricsstatus/*`
    were removed before this pass and are intentionally absent; saved
    `lyrics_status` tokens migrate to `tags`.
- `docs/FEATURES.md` — updated/added: Playback modes (single Play next incl.
  rows above current and shown non-active queue resume row); Manual lyrics
  translation per-song language/song_languages.json; Favorite translation
  languages; Automatic translation per-song note; Multi-value tags (default
  ON for four fields, one-time migration, split genre snapshot/synthetic
  ids/duplicates across genres, markers excluded) + Tags section bullet;
  Sort-name search; Cancel a seek drag pill; Song videos display modes
  (In cover/Fullscreen background, ±3 s sync, center-crop, scrims, lifecycle);
  Sharp covers (view-sized decode ≤ 2048 px, cover_xl); Queue screen compact
  drag/hold-accelerated edge scroll/30 dp badge/Locate pill 8 dp above
  chrome + IME sync/Play next menu/covers; Play again stepper modal and chip
  long-press + crossfade manual skip; Custom tags in tag editors; Background
  start resilience and Quick-search detach safety; Aurora default ribbon/More
  row/Discover order (Tags, Downloads); Capability-aware reference controls;
  Backup/restore song_languages.json; Downloads section rewritten for Review
  & edit, Browse library picker, destination/folders, owned library/covers,
  YouTube URL shapes/deadlines/retry caches, background reconciliation,
  size/completeness/cancel safety, reasons/Copy details, R8/English genre
  tags (TPE1/TPE2/TCOM/TCON, TXXX:LYRICS_STATUS) and Error completion.
- `AGENTS.md` — condensed Repository Code Map updated for LAME/NewPipe
  manifests + R8 rule, v12 unchanged, download metadata/tag/review/owned/
  presence/reconcile fields, `CustomTagRules`, `SongVideoDisplayMode`,
  `ExtraTagsIndex`/`ExtraTagsReader`, translation `song_languages.json`,
  default-on tag splitting + `GenreSplitIndex`/`genreNameById`/sort search,
  queue compact drag/30 dp ring/stepper, `SeekCancelPill` helpers,
  song-video display modes/scrims/sync, `SafeMediaNotificationProvider` and
  non-retrying foreground fallback, `onStartCommand` handshake, crossfade
  manual skip, new Preferences keys/migrations, lyrics favorites dialog,
  Tags/tag editor screens, Download pick/review/owned/snapshot, Resources
  (`nav_tags`, `ic_tag_24dp`, pick args, menu/XML notes), ADR range 086.
- `docs/agents/domain.md` — ADR count 85 -> 86, range ADR-001..ADR-086;
  extended ADR-085 summary for fw2/fw3 amendments; noted ADR-072 fw3
  foreground-start hardening; added ADR-086 summary.
- `docs/architecture/ADR-086-extra-tags-index.md` — new ADR (Status
  Accepted) for the shared extra-tags index, documented custom-tag
  classifier, Tags section replacing Lyrics status with saved navigation
  token migration, sort-name search and custom-tag editing, no Room change.
- `docs/architecture/ADR-085-in-app-downloads.md` — amended: destination
  root/folder switches/owned library/SAF fallback, tag conventions
  (TPE1/TPE2/TCOM/TCON, real genre TCON, TXXX:LYRICS_STATUS, composer,
  English genres, Error completion, duration check) and a "Run-12 fw2/fw3
  download hardening" block (Review & edit/pickers, owned library, shared
  YouTubeUrlParser, deadlines/completeness/cancel safety/presence, failure
  reasons/snapshot channel, R8); Related updated.
- `docs/architecture/ADR-072-notification-lifecycle-and-system-default.md` —
  Status noted amended run-12 fw3 (policy unchanged); added foreground-start
  hardening decision (SafeMediaNotificationProvider wrappers, non-retrying
  notification-only fallback, onStartCommand notification/placeholder
  handshake, super.onStartCommand guard, manifest checks); Related updated.
- `docs/AURORA_REFERENCE.md` — minimal stale capability correction: Tags is
  now implemented (Compose Tags section via ExtraTagsIndex); removed
  "Custom-tag and composer browsing" from Explicitly unavailable, leaving
  Lyrics QR sharing.

## Decisions

- Applied the earlier fw12b and fixer deltas too because the seeded integrated
  tree already contains them (Review & edit, library picker, owned library,
  deadlines, nav ribbon opt-in, default-on splitting, TXXX status, R8 rules,
  presence map, Error completion); applying only the ten fw12c deltas would
  have left `docs/FEATURES.md`/`CODE_MAP.md` describing reduced behavior that
  no longer exists. Where `lyrics-status-fw12b`'s Lyrics status screen was
  superseded by `tags-index-fw12c`, only the still-valid TXXX/real-genre and
  marker-exclusion wording was applied; Tags replaces it everywhere (no stale
  Lyrics status navigation wording existed in the docs because docs-sync12
  never applied the fw12b screen).
- Room stays v12; no schema bump, no new ADR for the localized fixes
  (ADR-072/ADR-085 amended, ADR-086 added for the shared index).
- `docs/MISSING_FEATURES.md` unchanged: no Musicolet gap was opened or closed
  by the fw12b/fw12c fixes (all worker deltas also stated no change), so the
  existing file was preserved untouched.
- `docs/AURORA_REFERENCE.md` was corrected only for the direct Tags
  capability contradiction created by tags-index-fw12c; unrelated content was
  preserved.
- No feature-source, version, metadata, contributor, README or non-English
  locale edits; no tests added; no device/emulator operated.

## Verification

- Reference check: all new file paths referenced by the run-12 fw2/fw3
  CODE_MAP section exist in the tree; all relative code/resource file paths
  cited in that new section resolve under `app/src/main/`; no stale
  Lyrics-status/26 dp/old TCON-marker/default-off splitting/old Play-after-
  current wording remains in the maintained feature docs (remaining matches
  are intentional historical contract notes or untouched pinned
  `docs/MUSICOLET_FEATURES.md`).
- One focused self-review of the working-tree diff: only `AGENTS.md`,
  `docs/AURORA_REFERENCE.md`, `docs/CODE_MAP.md`, `docs/FEATURES.md`,
  `docs/agents/domain.md`, `docs/architecture/ADR-072-...md`,
  `docs/architecture/ADR-085-in-app-downloads.md`, the new `ADR-086` and
  `openspec/changes/docs-sync-fw12c/` are modified/added.
- Compile gate `.orchestra/build-gate.ps1` run through PowerShell with all
  three tasks `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin`: **BUILD SUCCESSFUL, exit 0** (logs at
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\docs-sync-fw12c.log`).
  No Kotlin/KTS file was touched (no formatter run needed); no lint, assemble,
  emulator or device run.
