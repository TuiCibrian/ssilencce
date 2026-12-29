# ai-align-r11 tasks

- [x] `AiLyricsAligner`: normalized tokens, bounded DP alignment, reliable line matching,
      interpolation between neighbours with review flags, strict monotonic times within duration,
      `NoMatch` under half matched, `NoTimestamps`
- [x] Alignment state models (`AiSongAlignmentState`, `AiAlignmentFailure`, `AiAlignmentOrigin`)
- [x] `AiLyricsTranscriptionManager`: shared single job, metered confirmation, cancel, stages,
      `alignmentStates`, `requestAlignment`, `consumeAlignmentReview`, `dismissAlignmentError`
- [x] `LyricsUiState.Plain` tracks its lyrics source; `LyricsViewModel` exposes alignment state,
      request/cancel/consume methods and busy message
- [x] Three-dots menu "Sync with AI" entry for configured AI + plain lyrics only
- [x] Sync editor "Sync with AI" button for configured AI + plain (unstamped) lyrics only,
      running stages with Cancel, typed errors with Retry
- [x] Review in sync editor: populate aligned lines, mark interpolated lines for review,
      select/save the original lyrics source (including Downloaded), keep times editable
- [x] Shared metered confirmation modal reused by lyrics host and editor; host only shows
      transcription confirmations
- [x] English strings in `values/strings.xml`
- [x] Format touched Kotlin, compile gate github/fdroid/playstore debug Kotlin (serial)
- [x] Self-review and DOCS_DELTA/STATUS
