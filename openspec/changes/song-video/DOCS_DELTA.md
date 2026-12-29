# DOCS_DELTA — song-video (Run 8, F7)

## docs/FEATURES.md

In `## 7. Now Playing Screen`, after the **Per-song background color** bullet, add:

- **Song videos and GIFs** - Song overflow and Now Playing overflow offer **Set video or GIF…**
  (system photo picker, videos and images) and **Remove video**. The picked MP4, WebM or GIF is
  copied into internal storage as `files/song_media/<songId>.<ext>` (50 MiB cap, container
  signature checked; oversized or unsupported picks show a clear error) and **no database row is
  written**: the file's existence is the state. The current cover page only (Aurora and all legacy
  cover pagers) loops the clip muted in place of the cover, clipped to the effective cover shape
  (square/rounded/circle, carousel card included). Video uses a dedicated Media3 player with
  video-only track selection, audio focus disabled and no wake lock; GIFs use the platform
  animated-image decoder (API 28+) and `Movie` on API 26–27. The clip plays only while the Now
  Playing panel is expanded, the page is resumed and the screen is on; it pauses with the music
  when **Pause video with music** is on and releases the player when the panel/page/screen is
  hidden. Appearance adds a **Song videos** master switch (on by default; turning it off shows
  covers only) and the **Pause video with music** switch next to it (default on).

In `## 9. UI, Themes & System`, inside the existing **Backup/restore** bullet, apply after the
media-backup delta: replace "a picker over all thirteen content types — ... and Artist images"
with "a picker over all fourteen content types — ... Song videos and Artist images"; and after the
UI customization sentence add: "Manual backup also offers an optional **Song videos** entry
(unchecked by default) that writes `songVideos/<songId>.<ext>`; files over the existing 20 MiB
per-media guard are skipped and reported by the normal skipped-media message. Restore recognizes
`songVideos/*` entries independently, validates the `<songId>.<mp4|webm|gif>` name and magic bytes,
and tolerates archives without them."

## docs/CODE_MAP.md

Add entries (paths relative to `app/src/main/java/com/ssilencce/`):

- `data/local/video/SongVideoStore.kt` — file-backed per-song clip store under
  `files/song_media/<songId>.<ext>` (MP4/WebM/GIF, 50 MiB bounded copy, MIME/normalized-extension
  mapping, container signature checks, atomic replace, delete, backup-file listing and bounded
  archive restore); exposes a `revision` StateFlow so visible covers rebind after set/remove/restore.
- `playback/renderer/VideoOnlyTrackSelector.kt` — `DefaultTrackSelector` with audio and text track
  types disabled for the muted Now Playing clip player.
- `ui/component/views/SongVideoView.kt` — cover-sized overlay that loops a video with a dedicated
  ExoPlayer (`setAudioAttributes(..., false)`, `setWakeMode(NONE)`, volume 0, repeat one,
  center-crop TextureView) or an animated GIF (`ImageDecoder`/`AnimatedImageDrawable` on API 28+,
  `Movie` fallback), clips to a supplied corner radius through its outline provider, and is owned
  by the host's bind/active/release calls.
- `ui/screen/player/video/SongVideoPickerActivity.kt` — invisible `ComponentActivity` hosting the
  `PickVisualMedia` `ImageAndVideo` launcher; imports the selected clip into `SongVideoStore` and
  reports success/too-large/unsupported/failure with toasts.
- `ui/screen/player/video/SongVideoActions.kt` — shared pick/remove entry points used by the song
  overflow menu and `AbsPlayerFragment`.

Update these existing entries:

- `ui/screen/player/cover/page/ImageFragment.kt` — adds a video overlay per cover page, resolves
  the cover's actual corner radius from its `Shapeable` model, binds the song's clip only when the
  page is resumed and the host is visible, and refreshes on store revisions/preference changes.
- `ui/screen/player/cover/CoverPagerFragment.kt` — publishes Now Playing visibility (player
  show/hide), screen interactive state (screen on/off receiver registered only while started),
  music play state and inline/fullscreen-lyrics suppression to the cover pages so only the resumed
  page plays and everything is released when hidden.
- `ui/component/base/AbsPlayerFragment.kt` — handles the two new overflow actions, hides **Remove
  video** when the current song has no clip, forwards panel show/hide and fullscreen-lyrics state
  to the cover pager, and exposes `isPlayerShown`/`setCoverPlayerVisible` to the Aurora shell.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` / `AuroraPlayerFragment.kt` — adds the two
  overflow items (Remove only when a clip exists) and suppresses the clip while the Aurora overlay
  covers the player.
- `ui/adapters/song/SongAdapter.kt` — hides **Remove video** in song popup menus when no clip is
  set. `ui/component/menu/MenuItemClickExt.kt` — routes the song-overflow actions.
  `core/model/menu/MenuCustomizationGroup.kt` — catalogs both new song actions.
- `util/Preferences.kt` + `res/xml/preferences_screen_appearance.xml` — `song_videos_enabled`
  (default true) and `song_videos_pause_with_music` (default true) under Appearance.
- `util/backup/BackupExtras.kt` — adds `SongVideos` (`includedByDefault = false`).
- `util/backup/BackupArchivePolicy.kt`, `util/RestoreSummary.kt` — add the `songVideos/` path and
  `RestoreEntryKind.SongVideos` classification.
- `util/BackupHelper.kt` — writes selected clips as `songVideos/<name>` media entries and restores
  them through `SongVideoStore.restore` with the existing 20 MiB per-media limit.

## docs/MISSING_FEATURES.md

No change: `## 9. Now Playing screen` already says "No remaining feature gaps", and no appendix
bullet listed per-song videos/GIFs as missing.

## ADR

Create `docs/architecture/ADR-080-song-videos.md` (next free number):

```
# ADR-080: Song videos are file-backed and use a dedicated muted player

Status: Accepted

Context: Per-song MP4/WebM/GIF clips must ship in run 8 without a Room schema bump, without
adding dependencies beyond the run-8 allow-list, and without interfering with audio playback,
focus, notification controls or battery.

Decision: A clip lives at `files/song_media/<songId>.<ext>` and its existence is the entire
state. Imports are bounded to 50 MiB and validated by extension/MIME and container magic bytes.
The current Now Playing cover page renders the clip with a separate ExoPlayer instance
(video-only track selection, audio focus disabled, wake mode none, volume 0, repeat one) or the
platform animated-image decoder for GIFs; playback follows panel visibility, page resume and
screen interactive state, pauses with playback when the default-on Pause video with music
preference is set, and releases the player when hidden. Manual backup offers the clips as an
optional, off-by-default entry under `songVideos/`; restore validates the file name and content
again. Room stays v11.

Consequences: No migration or query path is needed and removing app storage removes all clips.
The second player is short-lived and silent. Clips are not available on the lock screen, widgets
or notifications, and backup skips individual clips over the existing 20 MiB media guard even
though playback accepts up to 50 MiB.
```

## Decisions

- **GIF decoding uses the platform decoder instead of Coil.** Run 8 permits no new dependencies
  (coil-gif is not in the allow-list), so `SongVideoView` uses `ImageDecoder`/
  `AnimatedImageDrawable` on API 28+ and `Movie` on API 26–27. The user-visible behavior required
  by the brief (looping, muted, clipped GIF) is unchanged.
- **Defaults:** the global Song videos switch and Pause video with music switch are ON, as the
  brief requires; users who set no clip see zero visual change. The backup entry is OFF by
  default, so scheduled backups (which use the default extra set) keep their previous contents.
- **Release vs pause:** hiding the panel, paging away or turning the screen off releases the
  player; pausing only the music keeps the player prepared on its current frame so resuming is
  instant. That matches "pauses with the music" and "released when hidden".
- **Backup size guard:** playback accepts up to 50 MiB, but the existing per-media backup guard
  (20 MiB) applies to clips as required by the shared backup contract; skipped clips are reported
  through the existing skipped-media message/log.
- **Remove action visibility:** hidden when no clip exists in the song menus and the legacy Now
  Playing menu; the Aurora menu also hides it. A stale/missing clip still returns the explicit
  "This song has no video." message.
