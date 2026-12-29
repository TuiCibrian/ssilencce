# DOCS_DELTA — emulator-qa-player-fw12c

## Summary

QA-only verification of five player/video cases on the final integration DebugApk (`apks.json`
Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`, SHA256 `36787BD4...CDE8A`). No source files,
docs, metadata or scripts were modified. Results: Case 1 PASS, Case 2 PASS, Case 3 PASS, Case 4
PASS, Case 5 PASS (with POCO visual checks requested). No source fixes were made; no separate
fixer hand-off was needed for an app FAIL.

## Decisions / notes

- Host and installed device `base.apk` SHA256 matched the supplied DebugApk manifest; data
  preserved, no reinstall/uninstall/clear.
- Case 3 sync measurement uses the generated clip's visible progress bar and
  `dumpsys media_session` position + `/proc/uptime` snapshots around each screenshot; the
  ~0.2–0.5 s negative deltas are consistent with clip frame decode/render latency and the
  400 ms sync tolerance is met in practice. With the default `Pause video with music = on`, all
  clips (including unsynced ones) freeze while music is paused; the unsynced 6 s clip was verified
  looping while music plays by observing its bar wrap 5.26→1.76→4.24→0.99 s while the song
  advanced 8.30→16.12 s.
- Case 4 exercised the Aurora non-squiggly Compose `SeekCancelableSliderRow` path (baseline
  `squiggly_seek_bar=false`) and the legacy `MusicSlider`/`SeekCancelPillOverlay` path; both
  emit a `TYPE_ANNOUNCEMENT` "Seek cancelled" accessibility event (captured with `uiautomator
  events`). A separate fixer is not requested.
- Case 5 fixtures shared one album name, so Aurora album art for the no-video "QA Player Cover"
  song is the album-shared 1024 px art from the first track (fixture artifact, not a stale page);
  GIF In-cover/fullscreen and MP4 fills were verified by pixel geometry.
- One emulator process exited unexpectedly between the legacy and Aurora switch steps (remote
  host/tooling interruption; no app FATAL/ANR found in logcat or in the post-run crash check).
  The same silent AVD was restarted via `scripts/mcp-emulator.ps1 start`, stream 3 re-muted, app
  state/preferences verified persisted, and testing resumed.
- Cleanup limitation: `files/datastore/appWidgetLayout-2`/`-3` (derived Glance widget layout
  DataStore caches; baseline sizes 248/258 bytes recorded in `baseline-datastore-ls.txt`, their
  binary contents were not captured before mutation) changed to 948/803 bytes during widget
  updates. `files/datastore/playback_state_v1.json` (absent at baseline) was removed. All six
  captured baseline files (Room DB + WAL + SHM, prefs, playback_state.xml, extra_tags_index.json)
  were restored and verified byte-identical by SHA256; fixture directory, MediaStore rows and
  internal `files/song_media` were removed and rescanned.
- Evidence lives only under `runtime/verify/results/run12-fw12c/player/` (`evidence/`,
  `screenshots/`, `tools/`, `fixtures/`); raw runtime evidence is not exported.

## docs/FEATURES.md

No change (QA verification only; features already documented by feature workers).

## docs/MISSING_FEATURES.md

No change.

## docs/CODE_MAP.md

No change.

## docs/agents/domain.md

No change; no ADR.

## AGENTS.md

No change.
