# Musicolet vs ssilencce — Feature Gaps & Superiorities

Complete comparison of user-facing features between Musicolet (see `docs/MUSICOLET_FEATURES.md`)
and ssilencce (see `docs/FEATURES.md`).

- **Part 1 — Features missing from ssilencce:** present in Musicolet, absent from ssilencce.
- **Part 2 — Shared features, better in Musicolet:** present in both apps, but Musicolet's
  implementation is more capable; the specific absent sub-features are cross-referenced to
  Part 1 instead of being repeated.

# Part 1 — Musicolet Features Missing from ssilencce

Items marked **(partial)** exist in ssilencce in a limited or different form; the gap is
described. Items in the appendix are not applicable to an open-source app.

## 1. Playback

- **Session survival beyond force-stop** — ssilencce now opts into restoring an active session after a system service/process restart; Android force-stop and an OS kill that never restarts the service remain outside app control.
- **Extra format playback (APE, WMA)** — AIFF/AIFC, DSF/DSDIFF, APE and ASF/WMA v1/v2/Pro now play through custom Media3 extractors and the locally built FFmpeg decoder extension, with an opt-in supplementary indexer for files MediaStore misses and container/codec/decoder/bit-depth rows in song info. APE support targets Monkey's Audio 3.98+; WMA Lossless and WMA Voice remain unsupported. Run-3 emulator QA (Android 16/API 36, x86_64) played FFmpeg-generated WMA v1/v2 to completion in Extensions mode; the focused retest passed `luckynight.ape` (MAC 3990) playback and seeking via the external-audio mini player with zero decode errors, plus WMA v1/v2 playback in Automatic mode. WMA Pro has no fixture and remains unverified; the real-world `luckynight.wma` sample is WMA Lossless (ASF tag 0x0163), so its rejection is expected rather than an ASF v1/v2/Pro defect.

## 2. Queues

No remaining feature gaps; see Part 2 §13 for the queue-screen comparison.

## 3. Shuffle & repeat

No remaining feature gaps.

## 4. Equalizer & sound

- **Surround sound** effect — the existing Android `Virtualizer` effect already provides stereo widening; no separate surround switch is needed.

## 5. Library & browsing

No remaining feature gaps.

## 6. Scanning & folder management

- **Welcome/setup wizard** — implemented: folder include/exclude, main music folder, rescan, a skippable SAF per-volume Storage access step (persisted tree URIs) and in-wizard tips.
- **Scan options** — video files can be scanned as audio (opt-in) and a Full file scan option covers audio files MediaStore missed. Hidden-folder and `.nomedia` overrides are still not offered because the MediaStore-based scanner cannot override Android's media index (documented in the wizard).
- **Rescan controls** — force rescan, scan on app start, auto rescan on media mount and unmount are implemented. A Musicolet-vs-system scanner choice is not offered; the opt-in Full file scan covers the practical gap on top of the system scanner.

## 7. Tags, lyrics & album art

- **Multi-song (batch) tag editing** across all fields and formats (ssilencce has a multi-select text-field and cover batch editor with Keep/Set/Clear, per-file values, per-field read-back, in-place backup/restore and session undo; the album/artist single-entity actions route to the same editor; the full runtime format matrix across ID3v1/v2, MP4, FLAC/Vorbis, OGG/Opus, WAV, AIFF, WMA, DFF and DSF remains unproven).

## 8. File operations

No remaining feature gaps; the external-audio mini player opens files from other apps via VIEW
intents without replacing the main queue (see `docs/FEATURES.md` §1).

## 9. Now Playing screen

No remaining feature gaps.

## 10. Quick access

No remaining feature gaps.

## 11. Notifications

- System is now the default: Media3 `MediaStyle` backed by the media session token, rendered by
  Android 13+ as the native media card. The Classic style remains selectable and is rendered by
  the app as a plain custom-view notification (no `MediaStyle`), so it is honored on Android 13
  and later, including HyperOS/POCO. The opt-in Small /
  Big simple / Big with upcoming songs styles still depend on the platform honoring custom media
  RemoteViews, so Android 13+ may show the system media controls for those styles. The Classic
  activity-open Close path is fixed in source (foreground/started state stopped, notification
  removed, paused queue persisted) but remains pending runtime verification; the fixed-APK retest
  was blocked by host emulator crashes, while the pre-fix APK verified the layout, favorite,
  paused-progress and swipe-away Close behavior. Android retains a bound paused service object
  because it cannot destroy a service that an activity still binds; the notification and
  foreground/started state are removed, and the next explicit play restores the notification.

## 12. Cast & Screencast (PRO)

- **Chromecast** — implemented in the `github`/`playstore` flavors (see `docs/FEATURES.md` section 8); `fdroid` stays GMS-free and has no Cast support. The opt-in **decode-on-device** option is now implemented (processed PCM/WAV streaming with ReplayGain, balance, mono, a software mirror of the in-app equalizer chain and playback speed/pitch; the system equalizer and reverb are not mirrored). No Cast receiver was available in the run-2 or run-3 QA host, so receiver playback, seek/reconnect and long-session memory remain unverified. Still missing vs Musicolet: the companion "cast plugin" app.
- **Screencast** — implemented for external presentation displays (HDMI, Miracast/wireless display, Chromecast-as-display routes exposed by the OS): the Now Playing screen is shown with `android.app.Presentation` without mirroring, and audio stays in the local playback pipeline so EQ, ReplayGain and crossfade keep working. EQ profiles keyed to a screencast display as such are implemented: while a presentation is active the equalizer offers a “Use with this display” association (normalized display name), the associated profile applies for the presentation and the previous profile is restored when it stops. Run-3 emulator QA found a presentation ComposeView owner crash and the missing Aurora screencast action; the focused default-GPU emulator retest passed Aurora launch, presentation start/stop without lifecycle errors, display association save, and restoration of the prior profile after stopping (simulated display; physical displays remain unverified). No remaining screencast gap vs Musicolet.

## 13. Headset, Bluetooth & USB

- No remaining feature gaps: configurable single/double/triple/long-press mapping, optional 4+
  Seek forward, 250–600 ms delay, the OEM/AVRCP disclaimer, the dedicated Next/Previous
  FF/Rewind override (always or long-audio-only) and output-device filtering for the headset
  mapping and resume-on-connect are implemented.

## 14. Backup & restore

- **Share the backup ZIP directly from the app** - no remaining gap for manual backups: a successful manual backup opens the "Backup saved" sheet and can share the archive. Scheduled archives remain in the user-chosen SAF folder without auto-share; that is intended behavior, not a missing feature.

## 15. Export / import

- Device-playlist import conflict handling (Keep both, Replace existing, Rename imported) is implemented; no remaining gap. Backup playlist restore intentionally keeps its separate non-interactive merge-into-existing policy instead of showing this dialog.

## 16. Interface & theming

No remaining feature gaps.

## 17. OEM support & battery guides

No remaining feature gaps.

## Appendix A — Partial overlaps (Musicolet feature exists in reduced form)

- **ReplayGain** — both can calculate tags and both expose use-embedded-tags, clipping/headroom,
  constant-volume and skip-already-tagged controls. ssilencce source implements standard/WAV-ID3v2 (explicit RIFF `ID3 ` chunk)/iTunes/Opus tag calculation and writes album gain only for complete albums; the current AA-06 checkpoint is not yet independently accepted, and final review, frozen build and device WAV/M4A gates remain pending.
- **Tag editor** — Musicolet batch-edits any field across formats; ssilencce has a multi-select text-field and cover batch editor with Keep/Set/Clear, per-file/per-field read-back, in-place backup/restore, session undo and single-entity routing; the full runtime format matrix remains unproven.
- **Album art change/remove** — both support it; both also offer a fullscreen zoom viewer, save to gallery and wallpaper targets (ssilencce: home, lock screen or both).
- **Backup** - both ZIP-based and both restore selectively (ssilencce's picker preselects nothing); automatic scheduled backup, structural verification, direct sharing of a manual backup from the post-backup sheet and selective restore of favorites, play counts, named queues, per-file resume positions, song notes and per-song speed/pitch are now implemented (ADR-043, ADR-048). No remaining backup/restore gap.
- **Widgets** - both have 3 widgets; ssilencce now has per-widget System/AlbumArt/Wallpaper themes, transparency with heuristic alpha floors, empty-state layouts and configure/reconfigure. AA-10 V4 source is live-integrated and independently reviewed; it remains unbuilt and runtime-pending. Measured bounds, TalkBack, contrast, wallpaper fallback, per-instance/delete-re-add, empty-state, API 26/27, exact-fit rounding and transparency runtime gates remain open. No AA-10 PASS.
- **Last.fm/ListenBrainz scrobbling** — ssilencce-only (not listed as gap).
- **Updater** — present in both (Musicolet via changelog checker, ssilencce via GitHub releases); no gap.
- **In-app downloads** — ssilencce-only (not listed as gap): github/fdroid downloads into the library folder (Deezer/song.link metadata, YouTube Music audio, local LAME MP3 encoding; ADR-085). Musicolet offers no equivalent, so no Part 1/Part 2 gap closes; the playstore build intentionally has no downloads entry point.

## Appendix B — Not applicable to ssilencce

- **PRO / IAP** — one-time purchase and subscriptions (Billing 8.3.0); ssilencce is free and open source.
- **Cast plugin companion app** detection.
- **"Our other apps" / Facebook / X / Instagram / Reddit / Telegram / YouTube / WhatsApp links** — store-identity features.
- **PairIP protection / obfuscation** — closed-source packaging concerns.

## Notes (Part 1)

- Source of gaps: `docs/FEATURES.md` (ssilencce, v-current) vs `docs/MUSICOLET_FEATURES.md` (Musicolet 6.14 build 530).
- "PRO" markers indicate features that are paid in Musicolet; they still count as gaps for ssilencce.
- ssilencce-only features (Media3 engine, smart shuffle modes, lyrics syllable/karaoke mode, AutoEq import, online lyrics providers, sync'd lyrics via TTML, Android Auto with media IDs, crash handler with reports, etc.) are intentionally not listed here.

# Part 2 — Shared Features, Better in Musicolet

Features that both apps have, but where Musicolet's implementation is more capable.
"Better" is judged strictly on documented capabilities, not subjective quality. Where a
specific absent sub-feature was already listed in Part 1, it is referenced instead of repeated.

## 1. Sleep timer

- Musicolet: stop after N songs, stop after this song, gradual fade-out, timer history with
  1-tap reuse, reset, "stop only music if UI is foreground".
- ssilencce: countdown, exact HH:MM end time, stop after N songs, stop after this song,
  fade-out, finish-last-song, timer history with 1-tap reuse/clear, "stop only music if UI
  is foreground". No remaining behavioral gap; a gradual fade whose length the user chooses
  is available for time modes (song modes stop at the track boundary).

## 2. Audio focus handling

- Musicolet: 4 levels — normal, ignore focus, ask before taking focus, resume after call.
- ssilencce: all four modes are wired through one controller (ADR-042, ADR-045), with a
  restorable request-bound Ask dialog; repeated play preserves consent, explicit/no-op pause
  and confirm/cancel/mode/release invalidate it. Strict autoplay policy for buggy car/device
  stacks is now implemented as an optional Bluetooth/car guard (standard or strict).

## 3. Pause/resume on BT & USB

- Musicolet: "only resume if paused by disconnect", "prevent unwanted autoplay" with strict
  mode for buggy devices/cars, resume on wired/BT connect.
- ssilencce: resume on connect, pause on disconnect, resume only if paused by disconnect,
  pause at zero volume with resume at any non-zero step, don't start playback when muted, and
  an unwanted-autoplay guard (5-second connect window or strict background blocking). The headset
  mapping and resume-on-connect can additionally be scoped to selected wired, USB and Bluetooth
  output devices; default is all devices.

## 4. FF/Rewind & track navigation

- Musicolet: configurable FF/Rewind durations, next/prev button override to FF/Rewind for
  headsets/remotes, FF/Rewind visible only for long audio.
- ssilencce: independent fast-forward/rewind durations, long-audio-only gating with
  next/previous fallback for headset seek commands, previous-button restart/always-previous
  behavior, configurable headset single/double/triple/long-press mapping with optional
  4+ Seek forward, and an optional dedicated Next/Previous override to FF/Rewind (always, or only
  when the long-audio rule allows seeking).

## 5. Playback speed & pitch

- Musicolet: up to 4 decimal places, per-song play speed, simple or advanced mode.
- ssilencce: global tempo (speed/pitch), an optional per-song override persisted in Room, and a
  default-off advanced speed mode with four-decimal text entry and 0.001x fine steps. No remaining
  feature gap in this section.

## 6. Session survival

- Musicolet: `TaskSaviour` service restores playback after the app process is killed.
- ssilencce: opt-in recovery restores an active queue/position after a system service restart
  (ADR-042); Android force-stop and OS kills that never restart the service cannot be bypassed.

## 7. Equalizer

- Musicolet: own engine or System equalizer, configurable band count (3/5/10/15/31),
  preamp, per-output-device profiles, per-Bluetooth-device EQ, EQ presets save/delete.
- ssilencce: three engine choices (classic Equalizer with device-fixed bands, DynamicsProcessing with 3/5/10/15/31 ISO bands and curve resampling, System/OEM panel hand-off), bass boost, virtualizer, loudness, compressor, limiter, profiles with broad output-type, exact hashed per-device and screencast-display profile associations, and JSON/AutoEq import-export (Musicolet lacks import/export).
- See Part 1 §4 (per-BT device).

## 8. ReplayGain

- Musicolet: read *and calculate* RG tags, album/track normalization, RG preamp + non-RG
  preamp, use-embedded-tags option, skip-or-reload, "convert RG to constant volume",
  headroom handling.
- ssilencce: reads and calculates standard, iTunes and Opus R128 tags; album/track modes,
  with-tag and non-RG preamps, peak limiting on 16/24-bit PCM. Calculation writes verified tags
  and writes album gain only when the complete album is selected (ADR-049). ssilencce now also
  exposes use-embedded-tags, prevent-clipping, headroom and constant-volume controls.
- No remaining ReplayGain control gaps vs Musicolet: skip already tagged songs, use-embedded-tags,
  clipping/headroom and constant-volume are implemented. The AA-06 calculation/writer checkpoint
  still needs its independent review and frozen-build/device gates.

## 9. Shuffle & repeat modes

- Musicolet: on/off/randomize, shuffle behaviors (per-queue, below-current-song), shuffle
  queue visible & reorderable, "shuffle and then…", "shuffle and play", repeat
  load-next-and-pause.
- ssilencce: matches on/off/randomize, per-queue and below-current shuffle behaviors, a visible
  and reorderable shuffled queue, multi-select shuffle actions and repeat load-next-and-pause; the
  two-axis repeat model now also matches the Musicolet song-end and queue-end choices (stop after
  this song, repeat song/queue, jump to the next saved queue with a first-queue wrap and
  resume-from-last-position, and optional reshuffle on queue repeat). The repeat controls now use the R2 one-button (Basic) / two-button (Advanced) model and a
  tabbed Basic/Advanced modal, and the shuffle button opens a floating Off/Shuffle/Randomize
  modal with a More shuffle modes entry. The remaining difference is
  the broader smart-shuffle strategy set ssilencce already has.

## 10. Sorting

- Musicolet: 14+ keys (title, filename, track number, album, artist, duration, year, date
  added, date last played, date modified, most/least played, path), ignore-keyword whitelist,
  experimental alphanumeric sorting.
- ssilencce: locale-aware collator with per-tag natural (alphanumeric) ordering that can be
  disabled per field (title, album, artist, album artist, composer, genre, file name,
  path/folder), article-ignoring (The/A/El…) with a user-editable keyword list, per-entity sort
  keys including filename, path, track number, date modified, date last played and most/least
  played; only Musicolet-specific sort options remain missing.

## 11. Play statistics

- Musicolet: Most Played with periods (week/month/12 months/year/all time), artist stats
  with play percentage, manual and automatic CSV export.
- ssilencce: period-aware Top Tracks/Top Artists with percentages, manual current-period CSV
  export (ADR-040) and optional automatic weekly/monthly/yearly export of the latest completed
  period; no remaining statistics CSV gap.

## 12. Playback history

- Musicolet: per-song playback history with clear-history for one/many songs.
- ssilencce: history tab with configurable cutoff and individual/multi-select removal; the
  deletion gap is closed.

## 13. Queue screen

- Musicolet: multiple queues with counter (position + total), scroll-to-current,
  swipe-right-to-remove, drag-reorder incl. multiple selected songs, album-art show/hide,
  quick search box.
- ssilencce: unified per-source named queues (album, artist, album artist, composer, genre, year,
  folder, playlist, search, all songs and smart lists), a Replace/Merge setting for an existing
  same-source queue, no separate playing queue, queue-local search, highlighted current song, position/total
  counter, scroll-to-current (also on
  Queue-tab re-tap), bidirectional swipe-to-remove with Undo (40 % positional or fling threshold,
  per-row pending gate), a 36 dp left drag handle for immediate reordering and key-based multi-select
  block drag, a separately drag-reorderable saved-queue list with a persisted manual order, an
  in-screen queue selector that shows any saved queue without interrupting playback,
  in-place editing of the shown saved queue (search, drag, swipe/Undo and row removal), and a
  Resume selected queue action, plus long-press selection (ADR-041, ADR-071, ADR-082); the header X removes the active
  saved queue after confirmation, opens the next saved queue paused, or stops/clears playback and
  dismisses the notification when it was the only queue. Queue filtering keeps original indices for
  actions. Selection and reordering are disabled during search or lock, and the full queue/current/stop
  positions are persisted after a block move.

## 14. Android Auto

- Musicolet: browses folders, album-artists, composers and playlists; FF/Rewind, favorite,
  current queue, shuffle controls; exported ContentProvider serving album art.
- ssilencce: hierarchical browsing via media IDs and automotive descriptor, including
  folders (flat or hierarchical), album artists, composers (API 30+), playlists and the
  current playback queue; Auto buttons cover FF/Rewind, favorite, shuffle and repeat.
  Artwork is served by the exported, read-only `CoverProvider` with opaque numeric ids or
  one-way tokens, bounded cached thumbnails, and Disable album art / Ghost mode enforcement.

## 15. Media notifications

- Musicolet: small / big simple / big advance styles, configurable compact/expanded button
  arrangement, upcoming songs, favorite button, replace-close-with-add-to-playlist,
  always-expanded, broadcast art to system lock screen.
- ssilencce: System (default) Media3 MediaStyle notification rendered by Android 13+ as the
  native media card with favorite, previous, play/pause, next and close, plus a Classic
  app-rendered notification with artwork, favorite, seek bar, close, previous/play-pause/next
  and an opt-in tappable three-item Up next list (shuffle and repeat aware, ghost-masked,
  refreshed on queue/media-item events); the Classic style is honored on Android 13+. There is
  also a custom Media3 notification provider with configurable
  compact/expanded buttons (previous, next, play/pause, favorite, FF, RW, close, shuffle,
  repeat), a favorite toggle, Close/Add-to-playlist replacement and an optional lock-screen
  artwork broadcast; opt-in Small / Big simple / Big with upcoming songs RemoteViews styles add
  a seek bar, always-expanded and theme / cover-palette / custom notification backgrounds, and
  still depend on the platform honoring custom media RemoteViews (Android 13+ may show system
  media controls for them). The notification is hidden while any app content activity is visible
  and is reposted when the last one stops; playback survives a recents swipe until closed from
  the notification, while a paused session is torn down on task removal. The system media style
  cannot render an upcoming list or a custom background.

## 16. Widgets

- Musicolet: 3 widgets (4×1, 4×1 Advanced, 4×3), horizontal resize, transparency, per-widget
  themes ("match system", "adapt from album art", "adapt from wallpaper"), per-widget
  configuration, empty-state layouts.
- ssilencce: 3 Glance widgets (responsive, card, full) with per-widget System/AlbumArt/Wallpaper
  themes, 0-100% transparency (0.35 surface / 0.30 scrim floors), empty-state layouts,
  configure/reconfigure and existing dynamic colors/layout style/third-line/corner radius.

## 17. Tag editor

- Musicolet: multi-song batch editing of every field across all formats (ID3v1/v2, MP4,
  FLAC/Vorbis, OGG/Opus, WAV, AIFF, WMA, DFF, DSF), batch artwork replace/delete.
- ssilencce: multi-select text-field and cover batch editor (17 fields, Keep/Set/Clear, common/Varies
  aggregation, per-file values and per-file/per-field read-back), full single-song editing,
  album/artist single-entity actions routed to the same batch editor,
  covers via Photo Picker, MusicBrainz search (Musicolet lacks MusicBrainz integration).
- Remaining: the runtime format matrix across every container/codec combination (the editor, batch
  cover replace/delete, session undo/rollback and in-place write backup/restore are implemented at
  source; no device PASS is claimed).
- See Part 1 §7 (full batch).

## 18. Backup & restore

- Musicolet: single ZIP with choose-what-to-restore, automatic backup with custom folder,
  share the ZIP, verification, restore warnings.
- ssilencce: selective ZIP backup/restore with structural verification and warnings
  (empty/non-backup/unrestorable), including settings, playlists, favorites, play counts, named
  queues, per-file resume positions, per-song speed/pitch, lyrics, lyrics translations, song
  notes and artist images; opt-in scheduled backups to a SAF folder and direct sharing of a
  manual backup from the post-backup sheet are also implemented (ADR-043, ADR-048). The local
  profile row and optional photo, the UI customization preset and optional song videos are
  included; manual backup offers four per-extra checkboxes (profile photo, UI customization,
  lyrics translations on by default; song videos off) and shows an approximate size for song
  videos; song-video clips are included up to 50 MiB each with separate 32 GiB/1000-entry
  restore bounds while other single media files over 20 MiB are skipped/reported, clip restore
  is atomic and free-space failures show clear messages. Restore exposes sixteen content
  types, with profile identity and profile photo as independent types. Scheduled archives
  remain in the user-chosen folder without auto-share; this is intended behavior, not a gap.

## 19. Playlist import/export

- Musicolet: M3U/M3U8/PLS export and import with conflict handling (replace/keep/rename).
- ssilencce: M3U/M3U8/PLS export and device-playlist import with Keep both, Replace existing and
  Rename imported; creates/replacements are transactional. Backup playlist restore keeps a
  separate non-interactive merge policy. No remaining conflict-handling gap for device import.

## 20. Album art handling

- Musicolet: change/remove per song or batch, `folder.jpg`/`cover.jpg`/`<album>.jpg`
  fallback, fullscreen zoom viewer, save to gallery, set as lock-screen wallpaper, disable
  loading everywhere.
- ssilencce: embedded/folder/MediaStore art with online covers (Deezer) and artist images
  (Musicolet lacks online covers), ignore-MediaStore option, fullscreen zoom viewer, save to gallery
  and home/lock/both wallpaper targets.
- Album-art loading can be disabled in Library > Advanced; no remaining Part 1 §7 gap.

## 21. App shortcuts

- Musicolet: play/search/shuffle plus launcher shortcuts for specific albums, artists,
  folders and playlists, ask-before-adding option.
- ssilencce: four built-in dynamic shortcuts plus per-entity album/artist/folder/playlist
  shortcuts with confirmation (ADR-044); the MIUI-specific permission guide is implemented in the
  battery & background guide.

## 22. Search integration

- Musicolet: quick search box at the bottom of every list, search history, system search
  with `MEDIA_PLAY_FROM_SEARCH`.
- ssilencce: inline quick search on all seven top-level lists, the queue (standard bottom search pill), the generic
  detail/statistics list and the song sections of album, artist, genre, year, folder and playlist
  detail (playlist filtering is drag-safe); settings search; global search with voice input,
  debounce, grouped results, filters, scoped searches, remembered submitted queries (last 20,
  removable chips) and `searchable.xml`.

## Notes (Part 2)

- Where ssilencce clearly wins or matches (lyrics with syllable/karaoke mode and online
  providers, Material You theming, scrobbling, smart shuffle, crash handler, EQ import/export),
  the feature is excluded from this list or the advantage is called out inline.
- "Better" is a capability comparison from the two reference documents, not an opinion on
  implementation quality.
