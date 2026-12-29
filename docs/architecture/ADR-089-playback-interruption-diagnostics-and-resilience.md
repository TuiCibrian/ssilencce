# ADR-089: Playback Interruption Diagnostics and Resilience

## Status

Accepted (run 12 fw12e). Amends ADR-042 (playback resilience), ADR-052 (dual-player crossfade)
and ADR-072 (notification lifecycle). Related: ADR-088 (durable coalesced queue persistence).

## Context

Users on HyperOS/Android 16 report playback pausing or stopping by itself while the screen is off
or the app is in the background, on speaker, wired headset and Bluetooth headphones, with no
reproducible pattern and no persisted record explaining the pause. Several existing paths could
produce a false pause: Media3's unconditional becoming-noisy handler, Bluetooth/wired receiver
callbacks that pause without checking the active output, route-change volume snapshots feeding
the mute policies, `isPlaying`-based session recovery losing intent while buffering or in a
transient focus loss, and foreground notification suppression based only on started activities.

## Decision

- Add `PlaybackDiagnostics`: a bounded in-memory ring (last 200 short entries) persisted off-main
  by one coalescing executor to `files/playback_diagnostics.log`. Each entry records timestamp,
  event/cause source, app visibility, screen state and active output device type. Record
  play/pause/stop/idle/queue-end transitions, all audio-focus changes, becoming-noisy and output
  disconnects (including ignored events), sleep timer, mute/zero-volume decisions, crossfade
  aborts, `PlaybackException` error codes, `onTaskRemoved`, teardown, low-memory/trim events,
  foreground-start denials and a process-restarted marker from an active-session marker. Expose
  Settings > Advanced > Playback diagnostics with Copy, Share and Clear.
- Do not let Media3 handle becoming-noisy directly and never pause on an unverified disconnect:
  verify with a grace period that the active output was an external device and that no external
  output remains (and Bluetooth A2DP is not still connected). Unrelated-device and route-flap
  broadcasts are ignored. A2DP/ACL/headset callbacks keep their existing preference opt-ins and
  share the same verification.
- Update `AudioOutputObserver`'s volume snapshot only on actual volume broadcasts; verify
  pause-on-zero-volume/prevent-playback-when-muted with fresh queries after a delay, requiring
  two confirmations while the screen is off, and recheck a blocked play request once.
- Keep `WAKE_MODE_LOCAL` on main and crossfade ExoPlayers, switching to `WAKE_MODE_NETWORK` for
  `http`/`https` items.
- Keep playback intent separate from `isPlaying` in `PersistentStorage`; preserve resume intent
  across repeated transient focus losses, keep ducking volume-only, pause on real permanent loss,
  and retry/check a session-recovery resume once when rejected outside mute/Ask gates.
- Treat the app content as notification-visible only while the screen is interactive: promote the
  media notification/foreground service on screen-off while playback is wanted, hide it again
  when interactive app content returns, and record foreground-start denials without retrying in
  a loop.
- After an unexpected background playback death, show a one-time prompt to the existing
  `PowerManagementGuide` battery/background screen when the app is battery-restricted
  (background restriction, not optimization-exempt, or rare/restricted standby bucket).

## Consequences

- A reproducible log of background pauses survives service/process restarts; diagnostics cost is
  a small file and rare off-main writes.
- Becoming-noisy/wired/BT disconnect pauses are delayed by the verification grace (300 ms, or
  900 ms for Bluetooth) and only happen for the active external output.
- Mute/zero-volume pause reacts after a short verification delay, more so with screen off.
- Room schema and stack choices are unchanged; this amends playback resilience and notification
  lifecycle behavior only.

## Related

- ADR-042, ADR-052, ADR-072, ADR-088, `openspec/changes/playback-interrupt-fw12e/`.
