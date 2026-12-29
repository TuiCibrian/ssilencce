# ai-transcribe-r11 tasks

- [x] `AiLyricsFormatter`: LRC conversion, word-time splitting, monotonic times within duration,
      duplicate/non-speech filtering, plain text and NoSpeech results
- [x] `TranscriptionClient`: optional upload started/finished callbacks for stage reporting
- [x] `AiLyricsFileEmbedder`: embed lyrics + `TXXX:LYRICS_STATUS = ToFix` via `MetadataWriter` with
      read-back verification
- [x] `LyricsRepository`: save stored lyrics with provider and invalidate embedded lyrics cache
- [x] `AiLyricsTranscriptionManager`: app-scoped single job, stages, cancel, metered prompt,
      review state, overwrite confirmation, save/discard, events and configured state
- [x] Koin registration and `LyricsViewModel` integration (state, events, refresh)
- [x] Empty lyrics UI: transcribe button, progress stages + Cancel, error Retry / Open settings
- [x] Three-dots menu entry (Transcribe / Cancel)
- [x] Review sheet: editable text, disclaimer, Save / Discard, optional file write with write
      permission request and overwrite confirmation
- [x] English strings in `values/strings.xml`
- [x] Compile gate github/fdroid/playstore debug Kotlin
- [x] Self-review and DOCS_DELTA/STATUS
