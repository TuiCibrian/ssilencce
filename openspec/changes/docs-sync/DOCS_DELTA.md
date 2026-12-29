# DOCS_DELTA - run 8 final docs-sync

## Scope

Applied the final `DOCS_DELTA.md` of all 13 run-8 briefs (`profile-hub`, `ui-customizer`,
`lyric-card`, `ig-spike`, `profile-insights`, `media-backup`, `song-video`, `lyrics-sync`,
`lyrics-translate`, `edits-image`, `edits-video`, `recap`, `share-edits`) plus the integrated
fixers/mergers (`fixer-ui-range8`, `fixer-photo-restore8`, `fixer-translation-display8`,
`fixer-lint13-unstable8`, `merger-song-video8`, `merger-edits-image8`, `merger-edits-video8`,
`merger-insights8`), reconciled against the final integrated code. Documentation only: no app
source, resource, string, test, version, metadata, README, contributor, translation, pinned
snapshot, build/config, device, git history or main-repo change. Room remains v11.

## Documents touched

- `docs/FEATURES.md` - final user-facing bullets for the profile hub/customize/section order,
  pause history, clear statistics, insights/achievements/discoveries/heatmap/rotation, recap hub
  (8-page monthly/yearly stories), lyric card, manual/automatic translation and display precedence,
  tap-sync/offset/speed, Customize UI (including Compose-only text scaling), song videos/GIFs,
  image edits, MP4/GIF export, share-edits sheet, Instagram Stories gating/manual upload,
  the 16-type restore picker and four optional backup entries.
- `docs/CODE_MAP.md` - new `2026-12 run8 additions and integration updates` section with per-file
  entries for all 69 new production/resource files and updated responsibilities for the changed
  build/manifest/preferences/backup/lyrics/player/profile/settings/theme/menu/resource files.
- `docs/MISSING_FEATURES.md` - Part 2 backup comparison updated for the final 16 restore types,
  four optional checkboxes and the 20 MiB media guard; no implemented gap was left listed.
- `AGENTS.md` - condensed Repository Code Map updated (profile/edits/theme/share-card stores and
  UI, edits/video/lyrics-translation/translation stores, font/ML Kit and Media3 Transformer
  dependencies, source sets, backup extras, profile/edit screens, resources) and ADR range
  `ADR-001 through ADR-081`.
- `docs/agents/domain.md` - count changed from 77 to 81 ADRs and ADR-078..081 cited in the
  key-decisions record.
- `docs/architecture/ADR-078-ui-customizer-theming.md` (new) - preferences-backed Aurora
  colors/stops/intensity/motion, AMOLED, radius, cover shape, Compose-only text scale, versioned
  preset validation/SAF/atomic apply/reset; no Room change.
- `docs/architecture/ADR-079-share-cards-and-instagram-app-id.md` (new) - reusable Compose
  PNG/FileProvider/MediaStore share cards; public Facebook App ID only for github/playstore,
  `<queries>` + per-MIME resolve gating; availability is App ID + resolve on release builds too,
  DEBUG gates logging only; direct Story payloads, 20 s preset/manual upload and failure behavior.
- `docs/architecture/ADR-080-song-videos-and-edits-export.md` (new) - file-backed
  `files/song_media/<songId>.<ext>` clips, muted lifecycle-bound auxiliary player, platform GIF
  decoding (no Coil GIF dependency), default-on switches/off-by-default backup, serializable edit
  drafts/recent storage, PNG via `ShareCardRenderer`, MP4 via Media3 Transformer/effect, in-repo
  GIF89a encoder, 60 s/10 s/8 MiB caps and cancel/cleanup.
- `docs/architecture/ADR-081-lyrics-translation-flavor-split.md` (new) - manual JSON translation
  in every flavor, manual-first display with embedded fallback, automatic ML Kit only in
  github/playstore via `src/mlkit` and a no-op `src/nomlkit` for fdroid, explicit model download
  with approximate size and Wi-Fi-only default, no Room change.
- `openspec/changes/docs-sync/STATUS` - `DONE`.
- `openspec/changes/docs-sync/DOCS_DELTA.md` - this report (the previous run-7b delta is preserved
  as `DOCS_DELTA_RUN7B.md`).

## Important decisions

- **Final backup composition:** sixteen restore content types; manual backup has four optional
  entries - Profile photo, UI customization + presets, Lyrics translations (default on) and Song
  videos (default off). Profile identity and Profile photo restore independently; the profile row
  is always written; `ZipItem.media` skips/reports single media files over 20 MiB while text/JSON
  entries are exempt.
- **Share-edits is final:** the `ig-spike` beta cover-share bullet is not documented. The final
  overflow shortcut is **Create cover edit**, and the export sheet is the single Instagram/gallery/
  Other apps surface. Instagram availability is not debug-only.
- **Recap supersedes the single story:** the Year in music card opens the monthly/yearly hub; each
  story has 8 pages and every page shares through the Recap template prefill.
- **Translation precedence:** a nonblank manual/automatic translation wins per line and suppresses
  the embedded translation for that line; the embedded line is only the fallback. Karaoke remains
  on the original line.
- **Platform GIF decision:** `SongVideoView` uses platform GIF decoding (ImageDecoder/
  AnimatedImageDrawable on API 28+, Movie on 26-27); no `coil-gif` or new dependency was added.
- **ADR numbering:** `edits-video` requested ADR-082 and an 82-count; the task/run plan reserves
  ADR-078..081 and ADR-080 for the full song-video + export pipeline. ADR-080 records the
  Transformer/GIF decision and the directory remains at 81. No ADR-082 exists.
- **Text scaling:** 90-120% applies to Compose Material typography only; hard-coded `sp` and
  legacy View text keep the platform font scale. Defaults preserve the pre-customizer look.

## Brief contradictions and supersessions

- **ADR numbering:** `edits-video/DOCS_DELTA.md` requests a new ADR-082 and an 82-count, while
  `DOCS_SYNC_TASK.md`/`RUN8_BACKLOG.md` reserve ADR-078..081 and give ADR-080 the full song-video +
  edits-export scope. I followed the run plan: the Transformer/GIF decision is recorded in
  ADR-080, the directory remains at 81 and no ADR-082 was created. This is the only concrete
  numbering contradiction; it does not change the implemented feature.
- `ig-spike` described a debug-only beta cover share; `share-edits` explicitly supersedes it. The
  docs contain only the final release-available whole-edit flow (DEBUG gates logging only).
- `profile-insights` described a five-page year story; `recap` supersedes it with the monthly/
  yearly hub and eight-page stories. The docs use the final hub behavior.
- `media-backup`/`lyrics-translate`/`song-video`/merger deltas evolved the restore picker from
  twelve to sixteen types and the manual-backup extras to four entries. The docs state only the
  final 16/4 composition.
- No Part 1/Part 2/Appendix A gap was listed for the profile, lyric-card, translation, song-video,
  edit/export, recap or share features, so no gap removal was invented; only the Part 2 backup
  comparison was updated to the final composition.

## Verification and unresolved limits

- Docs/source reconciliation only. No build, lint, assemble, emulator, device, screenshot or APK
  run was performed by this worker; the parent owns the build matrix and QA. The integrated tree
  was reported compile-green before docs-sync.
- The independent build matrix reported five Media3 `UnstableApi` opt-in lint errors (annotation-
  only). A separate own-worktree fixer is repairing them; no feature/API/behavior/map change is
  expected from that fixer. Runtime verification of the new features remains for QA.
- `docs/FEATURES.md`, `docs/CODE_MAP.md` and the ADRs are source-verified only; no runtime PASS is
  claimed for the profile hub/insights/recap, song-video lifecycle, tap-sync/offset, translation
  model download/display, image/video/GIF export, Instagram direct/manual share, live customizer
  application or the 16-type/4-extra backup flow.
- `docs/MUSICOLET_FEATURES.md`, README, metadata, translations, versions, tests, history and all
  app source/resources were left untouched.
