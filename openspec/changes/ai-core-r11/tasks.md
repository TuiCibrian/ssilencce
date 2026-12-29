# ai-core-r11 tasks

- [x] Add AI lyrics preference keys to `util/Preferences.kt`
- [x] `AiLyricsSettings` model + URL policy + SharedPreferences store
- [x] `AiCredentialStore` (own prefs file, Keystore, host-bound, no raw exposure)
- [x] Exclude credentials from BackupHelper, scheduled backups and backup/data-extraction XML
- [x] Dedicated Ktor/OkHttp client (no cache/logging/redirects, timeouts, bounded reads)
- [x] `TranscriptionClient` (streaming multipart, typed errors, 429 Retry-After, verbose->json retry)
- [x] `CorrectionClient` (chat/completions, numbered JSON, strict id/count validation, safe fallback)
- [x] `AudioUploadPreparer` (original <=24 MB or mono AAC m4a via Media3 Transformer, temp cleanup)
- [x] Koin registration (`aiLyricsKoinModule`)
- [x] Compile gate: github debug Kotlin, fdroid debug Kotlin, playstore debug Kotlin (serial)
- [x] Write `DOCS_DELTA.md` (interfaces, docs bullets, ADR text, decisions)
- [x] Self-review diff
- [x] `STATUS` DONE
