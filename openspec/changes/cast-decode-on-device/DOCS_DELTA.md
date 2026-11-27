# DOCS_DELTA - cast-decode-on-device

Changes are implemented in `app/src/main`, `app/src/cast` and `app/build.gradle.kts`.
fdroid behavior is unchanged: the preference is removed at runtime and the search index hides it.

## docs/FEATURES.md

Add this bullet to `## 8. Network & Integrations`, immediately after the **Chromecast** bullet:

- **Cast decode on device** - GitHub and Play Store only, opt-in and off by default
  (`Settings > Playback > Cast settings > Decode on device`). Instead of sending the source file URL,
  the embedded server exposes a live 16-bit PCM WAV stream fed by a transparent audio-sink tap after
  the balance, mono and ReplayGain processors. A sink mute keeps the phone silent while a local mirror
  decodes the same item as the receiver; the mirror follows play/pause, item changes and seeks (items
  are matched by media id, so shuffle order differences are safe) and only produces audio while the
  receiver has the item's stream open. Ring backpressure pauses decoding when a prefetched item runs
  ahead of the receiver, and the local player pauses at each track boundary until the next stream is
  read. Ring buffers are capped at four seconds (64 KiB minimum, 2 MiB maximum) and released when
  an item ends; capture, streams and mute stop on session end, server stop, service destroy or when
  the option is disabled. Limits: the equalizer (an output `AudioEffect`) and tempo (Media3's Sonic
  processor runs after the tap) are not part of the streamed signal, audio offload must be off, and
  the live WAV has no duration or range support, so receiver-side seeking reconnects at the mirrored
  position. Float output bypasses the custom sink chain, so the option then falls back to normal
  source-file casting.

## docs/MISSING_FEATURES.md

Replace the **Chromecast** bullet in `## 12. Cast & Screencast (PRO)` with:

- **Chromecast** - implemented in the `github`/`playstore` flavors (see `docs/FEATURES.md` section 8);
  `fdroid` stays GMS-free and has no Cast support. The opt-in **decode-on-device** option is now
  implemented (processed PCM/WAV streaming with ReplayGain, balance and mono applied; the equalizer
  and playback speed are not streamed). Still missing vs Musicolet: the companion "cast plugin" app.

Remove nothing else from this section: the cast-plugin detection bullet in the Musicolet checklist
appendix stays.

## docs/CODE_MAP.md

### New entries (place next to the existing `playback/` entries)

- `playback/cast/CastPcmStream.kt` - Bounded PCM stream and process-wide decode registry for Cast.
  - **Purpose:** Carry 16-bit PCM from the audio sink to the embedded Cast HTTP server without
    unbounded memory.
  - **Responsibilities:** Per-media-item ring buffer (4 s, 64 KiB-2 MiB, oldest complete frames
    dropped), format pinned on the first buffer, blocking reads with timeout, reader attach/detach
    callbacks, finish/drain, reset, buffer release when idle and cancellation; `CastDecodeRegistry`
    keeps the capture flag, current media id, stream map, reader set and main-thread reader listener.
  - **Inputs:** `PcmAudioFormat`, captured bytes from `CastPcmTapAudioProcessor`, reader sockets.
  - **Outputs:** Byte chunks for `CastMediaServer`, reader attach/detach events for the mirror.
  - **Dependencies:** `java.lang.Object` monitor (audio-thread wait/notify), `Handler(Looper.getMainLooper())`.
  - **Consumed by:** `CastPcmAudioProcessors.kt`, `CastMediaServer.kt`, `CastMediaItemConverter.kt`, `CastDecodeMirror.kt`.
  - **Related files:** `CastPcmAudioProcessors.kt`, `CastDecodeMirror.kt`.
  - **Notes:** `offer` never blocks the render thread; a format change is ignored rather than
    reinterpreting buffered bytes, because item transitions move to another stream.

- `playback/cast/CastPcmAudioProcessors.kt` - Transparent Cast PCM tap and sink mute processors.
  - **Purpose:** Capture the post-processing signal and keep the mirrored local output inaudible.
  - **Responsibilities:** `CastPcmTapAudioProcessor` copies 16/24/32-bit or float PCM to 16-bit LE
    when `CastDecodeRegistry.isCapturing`, forwards every buffer unchanged and flushes the active
    stream on sink flush/reset; `CastSinkMuteAudioProcessor` writes silence while capture is active.
  - **Inputs:** Sink PCM buffers, `AudioProcessor.AudioFormat`.
  - **Outputs:** Unchanged PCM to the sink; captured PCM to `CastDecodeRegistry`.
  - **Dependencies:** Media3 `BaseAudioProcessor`, `CastDecodeRegistry`.
  - **Consumed by:** `SsilencceRenderersFactory` (main player only; crossfade players do not include them).
  - **Related files:** `CastPcmStream.kt`, `playback/renderer/SsilencceRenderersFactory.kt`, `MainModule.kt`.
  - **Notes:** Off by default: one volatile read per buffer and a plain copy when not capturing.
    Playback speed is applied by Media3's Sonic processor after the tap, so the stream is source-rate.

### Updated entries

- `playback/renderer/SsilencceRenderersFactory.kt` - DefaultRenderersFactory subclass injecting balance,
  mono and ReplayGain processors into DefaultAudioSink and wrapping it in the gapless gate.
  - **Responsibilities:** buildAudioSink with the three existing processors plus the optional Cast PCM
    tap and sink mute (both appended after ReplayGain; mute last), float-output/playback-params passthrough.
  - **Inputs:** Context, BalanceAudioProcessor, ReplayGainAudioProcessor, optional
    CastPcmTapAudioProcessor and CastSinkMuteAudioProcessor.
  - **Related files:** BalanceAudioProcessor.kt, ReplayGainAudioProcessor.kt, CastPcmAudioProcessors.kt.
  - **Notes:** Crossfade players call the factory without the Cast processors, so their signal never
    reaches the cast streams.

- `util/Preferences.kt` - add to the Responsibilities list: `castDecodeOnDevice` typed flag
  (`CAST_DECODE_ON_DEVICE`, default off).

- `playback/PlaybackService.kt` - add to the Notes: injects the shared Cast tap/mute processors into
  the main renderer factory, releases `CastDecodeRegistry` in `onDestroy`, and skips
  `persistTrackPositionOnDestroy` while casting.

- `ui/screen/settings/PreferencesScreenFragment.kt` - add to the Responsibilities list:
  `PlaybackPreferencesFragment` removes the `cast_settings` category when
  `R.bool.enable_cast_playback` is false (fdroid).

- `ui/screen/settings/SettingsSearchIndex.kt` - add to the Notes: skips `cast_settings` and
  `cast_decode_on_device` when the flavor disables Cast.

- `app/src/cast/java/com/ssilencce/playback/cast/CastMediaServer.kt` - Embedded LAN HTTP server.
  - **Responsibilities (replace first sentence):** Bind a random LAN port, register tokenised
    resources, parse GET/HEAD, serve `Range`/`206` for files and artwork, serve registered live PCM
    streams as chunked `audio/wav` with unknown RIFF/data sizes and `Accept-Ranges: none`, and cancel
    live readers/resources on stop.
  - **Dependencies:** `ServerSocket`, `ContentResolver`, `NetworkInterface`, `CastDecodeRegistry`.
  - **Notes:** Live streams never block the audio thread; the receiver's connection is registered
    with the stream so stop cancels it, and a HEAD response is header-only.

- `app/src/cast/java/com/ssilencce/playback/cast/CastMediaItemConverter.kt` - Local/Cast item adapter.
  - **Responsibilities:** Add: when `Preferences.castDecodeOnDevice` is on and the item has a media id,
    register a decoded live stream (`registerDecodedAudio`) and send its URL with `audio/wav`; otherwise
    keep the source-file URL path.
  - **Notes:** Add: the stream is keyed by the media id, so the reverse mapping and process-recreation
    rebuild still work.

- `app/src/cast/java/com/ssilencce/playback/cast/CastPlaybackImpl.kt` - Real Chromecast implementation.
  - **Responsibilities:** Add: create/attach the `CastDecodeMirror` when the session player is built,
    stop it before ending a session/server and release it with the server; `stopServer` also clears
    the decode registry streams.

- `app/build.gradle.kts` - add `enable_cast_playback` resValue (`true` github/playstore, `false` fdroid).

- `res/xml/preferences_screen_playback.xml` - add the `cast_settings` category with the
  `cast_decode_on_device` switch (removed at runtime on fdroid).

### New flavor entry (place before `app/src/cast/AndroidManifest.xml`)

- `app/src/cast/java/com/ssilencce/playback/cast/CastDecodeMirror.kt` - Local decode mirror for Cast.
  - **Purpose:** Keep the local ExoPlayer decoding the item the receiver is playing so the tap can
    stream it, without a second player instance.
  - **Responsibilities:** Drive play intent/prepare/seek on the raw local `ExoPlayer` from the session
    player; match items by media id (shuffle/reorder safe); enable/disable the registry capture and
    follow reader attach/detach so production starts only when the receiver reads the item's stream;
    pause an item with no open stream and apply ring backpressure when a prefetched item runs ahead;
    react to the preference and
    stop on session end/release.
  - **Inputs:** Local `AdvancedForwardingPlayer`, session `Player` events, `Preferences.castDecodeOnDevice`.
  - **Outputs:** Local player commands, registry capture/active-item changes.
  - **Dependencies:** Media3 `Player`/`ExoPlayer`, `CastDecodeRegistry`, `Preferences`.
  - **Consumed by:** `CastPlaybackImpl`.
  - **Related files:** `CastPlaybackImpl.kt`, `CastPcmStream.kt`, `CastMediaServer.kt`.
  - **Notes:** The equalizer and playback speed are intentionally not mirrored: EQ is an output
    `AudioEffect` and Sonic runs after the tap. The local sink is muted by the sink mute processor;
    no extra wake lock is taken (the existing playback wake lock on the main player applies).

## docs/agents/domain.md

- Change the ADR count line from "65 ADRs, ADR-001 through ADR-065" to
  "66 ADRs, ADR-001 through ADR-066".
- Append to the ADR-052...ADR-065 paragraph: "ADR-066 adds the opt-in Cast decode-on-device mode
  (tap + sink mute + local mirror + live PCM WAV stream, github/playstore only)."

## AGENTS.md

- In the `playback/cast/` bullet of the Repository Code Map, append: "plus `CastPcmStream.kt`
  (bounded ring buffer + `CastDecodeRegistry` reader/capture handshake) and
  `CastPcmAudioProcessors.kt` (transparent PCM tap and sink mute in the main player chain); the cast
  flavor adds `CastDecodeMirror.kt`, and `CastMediaServer` also serves live `audio/wav` streams."
- In the `playback/` renderer bullet, note the optional Cast tap/mute processors.
- In the `util/Preferences.kt` bullet, add "Cast decode-on-device".
- In the `playback/PlaybackService.kt` bullet, add "Cast decode mirror/tap lifecycle".

## ADR draft: docs/architecture/ADR-066-cast-decode-on-device.md

# ADR-066: Opt-in Cast decode-on-device PCM streaming

## Status

Proposed - implemented in the `cast-decode-on-device` change, device verification pending.

## Context

Casting currently sends the source file URL, so the receiver bypasses the phone's ReplayGain,
balance, mono and other processing. Musicolet parity also lists a decode-on-device option. The
existing playback pipeline already installs custom `AudioProcessor`s in `DefaultAudioSink`, and the
Cast flavor already owns an embedded LAN HTTP server. The app must not add unbounded memory or
extra wake locks, and fdroid must stay GMS-free.

## Decision

- Add two transparent processors at the end of the main player's audio chain: a PCM tap after
  balance/mono/ReplayGain and a sink mute last. They are inert unless the Cast mirror enables
  capture, so local playback and all other flavors keep the previous behavior.
- The tap copies 16-bit little-endian PCM into one ring buffer per media item, bounded to four
  seconds (64 KiB-2 MiB); the audio thread drops the oldest complete frames instead of blocking.
- `CastDecodeRegistry` (main) is the handshake: the mirror selects the current item, capture is
  active only while a remote session is playing, and a stream starts producing only after the
  receiver opens that item's HTTP request (reader attach). A reader detach stops production, and
  ring high/low watermarks pause/resume the producer when a prefetched item runs ahead.
- `CastMediaServer` serves each decoded item as a live `audio/wav` response: RIFF/data sizes
  0xFFFFFFFF, chunked transfer, no range support. A new connection replaces the old reader.
- `CastDecodeMirror` (cast flavor) drives the raw local `ExoPlayer` from the session player:
  preparation, play intent, item changes and seeks, matching items by media id. The local item is
  the audio boundary; ring backpressure pauses decoding when a prefetched item runs ahead, and an
  item without an open stream stays paused at its start. The local sink is muted, so only the
  receiver is audible.
- The preference is opt-in (default off) and exists only in the Cast flavors. Session end, server
  stop and service destroy stop the mirror, clear the streams and unmute the sink.

## Consequences

- The receiver receives ReplayGain/balance/mono-processed music, and no new server-side file
  exposure is introduced.
- The phone decodes the item again in real time, so battery/CPU cost is higher while casting. The
  equalizer (an output `AudioEffect`), tempo (Sonic, after the tap) and audio offload are not
  supported in this mode; this is documented in the setting summary and FEATURES.
- The live WAV has no duration or range support; receiver-side seeking reconnects at the mirrored
  position. The receiver's own buffering can repeat a few milliseconds at a track boundary.
- Float output bypasses the custom processor chain in `DefaultAudioSink`, so the option is ignored
  (source-file casting continues) in that configuration. Zeroing the mirrored player volume is a
  second line of defense for the local output.
- No new wake locks or polling loops are introduced; the existing playback wake lock covers the
  mirror. fdroid never compiles the mirror and hides the preference.

## Decisions

- The category is placed in the existing Playback settings screen (titled "Cast settings") instead
  of a new navigation destination, because there is only one option. fdroid removes the category
  at runtime and the settings search skips it.
- Configured through `resValue("bool", "enable_cast_playback", ...)` per flavor, matching the
  existing flavor bools, so no flavor-specific XML is needed.
- The mirror reuses the main player (not a second ExoPlayer) so the true playback pipeline,
  AudioTrack and audio session are the ones being captured; the sink mute keeps the phone silent.
- Capture starts only after the receiver's HTTP GET attaches, which avoids a large decoder lead and
  makes track boundaries follow the receiver. Reader detach pauses production to save battery, and
  ring high/low watermarks pace a prefetched item instead of overflowing.
- Changing the option during a cast session stops capture/mute immediately; enabling it during a
  session takes effect for the next session because the queue URLs were already sent. The summary
  says "Applies to new cast sessions".

## Remaining work (deferred)

- Device verification against the default receiver: chunked WAV playback, seek/reconnect behavior
  and long-session memory are not runtime-tested yet.
- Optional: apply the equalizer curve in software to the tapped copy, or move the tap after Sonic
  with a dedicated sink chain, if the missing EQ/tempo becomes a blocker.
- Optional: write the item duration into the WAV header/MediaInfo to make the receiver's seek bar
  meaningful; currently the live stream is unseekable and reconnects on seek.
- Optional: propagate phone audio-focus loss to the Cast receiver while mirroring. The producer is
  paced by ring backpressure; the drop-oldest path remains a safety net for a stalled reader.
