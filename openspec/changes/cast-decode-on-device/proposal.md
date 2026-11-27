# Cast: decode on device

## Why

Chromecast playback sends the source file URL to the receiver, so the phone's audio pipeline
(volume leveling/ReplayGain, balance, mono, in-app processing) does not affect what the receiver
plays. Some users also cast formats or containers their receiver handles poorly. Decoding the
music on the phone and sending a plain PCM (WAV) stream lets the existing playback pipeline shape
the sound before it leaves the phone.

## What Changes

- New opt-in **Cast settings → Decode on device** switch (github/playstore flavors only, default
  off). fdroid builds keep the current behavior and never show the setting.
- A transparent PCM tap processor is inserted at the end of the main player's audio processor
  chain (after balance/mono/ReplayGain, before the output mute) and copies 16-bit PCM into a
  bounded ring buffer whenever a Cast session runs with the option enabled.
- A silent sink mute processor keeps the locally decoded audio inaudible while the receiver plays
  the streamed copy.
- A small mirror drives the local player from the Cast player (play/pause, seek, track change,
  playback parameters) so the tap produces the audio that is playing remotely.
- The embedded Cast LAN server gains a live `audio/wav` endpoint backed by the ring buffer
  (WAV header with unknown length, `Accept-Ranges: none`), and the media converter points Cast
  queue items at that endpoint when the option is enabled.
- Streams and the mirror stop cleanly when the session ends, when the server stops, or when the
  option is turned off.

## Known limits (documented in DOCS_DELTA)

- The in-app/system equalizer is an `AudioEffect` on the output AudioTrack, so it is applied after
  the tap and is not part of the streamed PCM.
- Tempo/pitch are handled by Media3's Sonic processor after the custom processor chain, so they
  are not part of the streamed PCM either.
- The live stream has no meaningful duration and ignores range requests; receiver-side seeking
  restarts the stream at the mirrored position.
- Audio offload must be off for the tap to see PCM.
