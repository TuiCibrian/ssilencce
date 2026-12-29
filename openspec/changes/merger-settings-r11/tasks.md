# merger-settings-r11 tasks

- [x] Apply the full ai-settings-r11 patch manifest and verify every patched blob/file
- [x] Resolve `AiLyricsModule.kt` overlap (AiConnectionTester + AiLyricsTranscriptionManager)
- [x] Resolve `values/strings.xml` duplicate `ai_lyrics_error_*` keys (keep both briefs' behavior)
- [x] Adjust `AiLyricsText.kt` rate-limit no-seconds mapping to the shared no-wait string
- [x] Format touched Kotlin files with ktlint 1.8.0
- [x] Compile gates: github, fdroid, playstore debug Kotlin (serial, shared one-slot gate)
- [x] Focused self-review and write DOCS_DELTA.md / STATUS
