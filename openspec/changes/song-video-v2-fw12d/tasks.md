# Tasks — song-video-v2-fw12d

- [x] Per-song config model + store (show video, display override, per-mode transforms) + backup/restore
- [x] Compose crop/scale editor (pinch 1x..4x, pan, double-tap reset, Done/Cancel) + aspect ratio handoff
- [x] Apply transforms in SongVideoView (TextureView matrix + GIF matrix)
- [x] Open editor on Fullscreen background selection (global and per song) and overflow Adjust video
- [x] Per-song Show cover / Show video toggle in Now Playing overflow and song-video actions
- [x] Lyrics over fullscreen video behind inline and fullscreen lyrics with readable scrim; In cover suppression unchanged
- [x] Quality: max-resolution video track selector, decoded-size Surface buffer, full-size GIF decode, filtering
- [x] String resources + manifest activity + menu entries
- [x] Compile gate (github/fdroid/playstore), format touched files, self-review
- [x] DOCS_DELTA + QA_REPORT/STATUS
- [x] On-emulator 1920x1080 measurement on silent ssilencce-mcp: in-cover 466x466 and fullscreen 540x1200 view px, decoded 1920x1080 + surface buffer 1920x1080, matrix-only transforms, byte-identical import hashes, GIF full-size decode, editor pinch/pan/reset/Done/Cancel, Show cover retention, per-song isolation, lyrics-over-video scrim, lifecycle (collapse/screen-off/home)
- [x] Remove temporary measurement instrumentation; ktlint + three-flavor compile gate green on final source
- [x] Fixture cleanup, exact baseline restore + raw/logical verification, guest sync, graceful emulator stop verified, `.orchestra/DEVICE_RELEASED` written
- [x] Premeasurement `playback_state.xml` orphan `shuffle_order` drift analyzed from source/captures (expected restore-path derived-state cleanup, queue order intact); both 454 B and 348 B versions preserved under `runtime/verify/results/run12-fw12d/video-v2/evidence/`
