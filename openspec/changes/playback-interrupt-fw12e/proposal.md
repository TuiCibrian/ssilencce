# Playback interruption diagnostics and hardening (fw12e)

## Why

Playback on a POCO C75 (HyperOS 3 / Android 16) pauses or stops by itself while the screen is off
or the app is in the background, on the speaker as well as wired and Bluetooth headphones, with no
reproducible pattern. There is currently no persisted record of why the service or player paused,
stopped or tore down, so the failure cannot be diagnosed after the fact.

## What Changes

- Add a bounded persisted playback-diagnostics ring buffer (last 200 entries, small file, written
  off-main, no per-frame writes). Each entry records the transition/teardown, its cause/source,
  timestamp, app visibility, screen state and active output device type.
- Record pause/stop/idle transitions, service teardown/low-memory/trim events, audio-focus changes,
  becoming-noisy/output-disconnect events, sleep timer, mute/zero-volume policies, queue end/stop
  after, crossfade aborts, player errors (PlaybackException code), onTaskRemoved, rejected
  foreground-service promotions and a process-restarted marker after process death.
- Expose a "Playback diagnostics" entry in Settings > Advanced with Copy, Share and Clear actions.
- Harden playback:
  - ExoPlayer wake mode `WAKE_MODE_LOCAL` (main and crossfade players), `WAKE_MODE_NETWORK` for
    network (http/https) media items.
  - Keep the foreground service while playing; treat screen-off as not app-content-visible for
    notification/FGS suppression and re-promote on screen-off while playback continues.
  - Audio focus: transient loss resumes on gain, ducking never pauses, only permanent loss pauses;
    focus events are diagnosed with their exact type.
  - Becoming-noisy and output-disconnect pauses require a verified actual disconnect of the active
    external output after a short settle window; Bluetooth route flaps/codec renegotiation and
    disconnect broadcasts for an inactive device no longer pause.
  - Pause-on-zero-volume and prevent-playback-when-muted only act after fresh re-verification and
    ignore volume emissions caused by route/device changes while the screen is off.
  - Session recovery tracks playback intent (not merely `isPlaying`) so buffering/transient focus
    loss cannot clear the active marker and restart leaves playback playing, while a real pause
    never auto-resumes.
  - Show a one-time prompt pointing to the existing battery/background guide when the app is
    battery-restricted and playback died in the background.
