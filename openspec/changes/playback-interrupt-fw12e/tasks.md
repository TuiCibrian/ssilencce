# Tasks

- [x] Create `PlaybackDiagnostics` bounded persisted ring buffer (200 entries, off-main flushes)
- [x] Record pause/play/idle/queue-end transitions with causes and snapshots everywhere
- [x] Record service teardown, onTaskRemoved, low memory/onTrimMemory and FGS start denial
- [x] Record process restarted marker after abrupt process death
- [x] Settings > Advanced "Playback diagnostics" modal with Copy, Share and Clear
- [x] Wake mode LOCAL on main and crossfade players, NETWORK for remote/network media
- [x] Keep foreground service while playing and promote on screen-off/background
- [x] Audio focus diagnostics + transient resume / duck-no-pause / permanent-loss pause audit fixes
- [x] Verified becoming-noisy / output-disconnect handling (ignore BT flaps/inactive devices)
- [x] Debounced/verified pause-on-zero-volume and muted rules (no spurious screen-off triggers)
- [x] Session recovery playback-intent tracking so restart never leaves playback paused
- [x] One-time battery-restriction prompt to existing battery guide after background playback death
- [x] English strings only in values/strings.xml
- [x] Compile gate + ktlint format, self-review, DOCS_DELTA, QA_REPORT, STATUS
