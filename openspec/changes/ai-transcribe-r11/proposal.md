# ai-transcribe-r11 proposal

## Why

Users without local or online lyrics need an explicit way to transcribe a song with a configured
OpenAI-compatible AI provider, review the result, and store it as the song's lyrics. The
transcription can take minutes and must not depend on the lyrics screen staying open or block
playback.

## What Changes

- Add an application-scoped, single-job `AiLyricsTranscriptionManager` keyed by song id:
  preparing, uploading, transcribing, correcting stages with Cancel; one active request at a time;
  metered-network confirmation with an approximate upload size; results kept in memory until
  reviewed, saved or discarded (survives rotation and leaving the screen until process death).
- Convert `TranscriptionResult` into LRC (`[mm:ss.xx]`) by splitting long segments using word times
  when available, enforcing monotonic starts within the song duration, dropping empty/non-speech
  and consecutive duplicate lines; text-only results become plain lyrics; no speech becomes
  "No vocals detected" without saving.
- Show "Transcribe with AI" in the empty inline/fullscreen lyrics view and in the lyrics three-dots
  menu only when enabled and configured. Show progress stages with Cancel and clear errors with
  Retry / Open settings.
- Add a non-dismissible review sheet with editable text, the AI disclaimer, Save / Discard and an
  optional (default off) "also write to the song file" checkbox. Saving stores the lyrics as
  downloaded lyrics with provider `AI (<model>)`, confirms before replacing lyrics that appeared
  meanwhile, and optionally embeds lyrics plus `TXXX:LYRICS_STATUS = ToFix` through the existing
  tag writer with its write-permission request and read-back verification (genre untouched).
- Refresh the lyrics screens immediately after saving.
