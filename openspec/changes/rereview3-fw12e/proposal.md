# Proposal — rereview3-fw12e

## Why

`qa-playback-fw12e` Case 1 failed because a background natural queue-end `NextQueue`
switch lost the playback service's foreground state (a notification refresh passed
`startInForegroundRequired = false`, detaching the service, and the next Media3 promotion
from the background was denied). `fixer-fgs-queueswitch-fw12e` changed
`PlaybackService.kt` to keep the service foreground across timeline replacements and
active playback. This worker performs the requested tiny, read-only re-review of exactly
that change.

## What Changes

- Inspect only the `fixer-fgs-queueswitch-fw12e` delta in
  `app/src/main/java/com/ssilencce/playback/PlaybackService.kt` (against the pre-fixer
  blob `10b7235c`, post-fixer blob `9a3cf689`), its openspec records and the Case 1
  evidence in `qa-artifacts/fw12e/qa-playback-fw12e.md`.
- Verify with Media3 1.10.1 bytecode (local Gradle cache: `MediaSessionService`,
  `MediaNotificationManager`, `ExoPlayerImpl`) that the foreground/detach behavior and
  timeout paths are as assumed.
- Check foreground retention during replacements, guard clearing on every lifecycle
  transition (including real user pause/stop and battery rule 6), no background FGS
  attempts, no leaks/timers/wakelocks, notification-only fallback and close-from-
  notification X, and main-looper thread safety.
- Write `REVIEW.md` with explicit PASS/FAIL, `DOCS_DELTA.md`, `STATUS`. No source edits,
  no build/lint run, no device/emulator use.
