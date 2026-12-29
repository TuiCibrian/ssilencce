# Tasks

- [x] Apply `dl-pipeline.patch` (19 paths) onto the seeded checkpoint.
- [x] Resolve `DownloadsKoinModule.kt` conflict: real NewPipe matcher + real
      LAME transcoder + real `WorkDownloadManager` (concrete + `DownloadManager`
      binding for worker/receiver); no placeholders remain.
- [x] Preserve checkpoint bindings: src/main tag-writer/lyrics-resolver in
      `MainModule`, flavor source sets/dependencies, moduleignore/min26 fixes.
- [x] Preserve final pipeline behavior: Room v12 + `MIGRATION_11_12` + DAO
      registration, `downloads_wifi_only` / `downloads_paused` keys, downloads
      manifest permission/receiver, foreground worker/notifications, rooted
      no-clobber + duplicate safety. No behavior or UI changes.
- [x] Compile gate (shared 2-slot): github + fdroid + playstore Kotlin compile.
- [x] ktlint format/check on touched files.
- [x] Focused own-delta review vs `.orchestra/PATCH_BASE` (pipeline paths only).
