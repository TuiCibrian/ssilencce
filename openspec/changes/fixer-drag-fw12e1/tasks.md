# Tasks — fixer-drag-fw12e1

- [x] Read protocol/brief, retained `SOURCE-DRAG-FAIL.md` and read-only original evidence.
- [x] Verify retained detector/fixture interpretation against raw frames (BEFORE -49 constant;
      failed AFTER +14 first compact, `Sub Two C` absent i=57..84; returns after cancel).
- [x] Apply original `queue-drag-start-fw12e.patch`, 3-way merge `QueueScreen.kt` against the
      frozen 6-feature tree 492e96e9; preserve original openspec feature notes.
- [x] Fix vanishing picked row: wrap `clipToBounds`/`animateContentSize` with compensation layer.
- [x] Fix first-frame anchor: viewport coordinate conversion (`+ QueueListTopPadding`) and
      press + touch-slop anchor compensation for single-row and block drags.
- [x] Format touched Kotlin (`scripts/ktlint.ps1 format` + `check`, exit 0).
- [x] Shared 1-slot gate all 3 flavors green (combined final log exit 0; earlier retry for
      playstore OOM; gate performed internal `gradlew --stop`, no manual stop).
- [x] Fixed measurement APK built via shared gate `:app:assembleGithubDebug`, copied with sha256.
- [x] Device lease: fresh complete populated baseline captured and verified (expected ordered
      `c9d0245e`, logical `85a97713`, counts/MediaStore 58); own APK installed `-r` only.
- [x] Retest failed case `after-nonactive-top` only (silent, default GPU, `-no-audio`, stream 3
      volume 0 + mute): first compact y=296.0 (error 0.0), all 46 compact frames i=38..83
      anchored at 296.0 with score >=0.995, no missing frames, row visible through cancel.
- [x] Restore exact baseline + settings, remove own fixtures/cache artifacts, guest sync; verify
      raw tree/file hashes, ordered rows, logical dump, raw DB re-extract and settings equal.
- [x] Graceful `-KillEmulator`; qemu/emulator exited 20.9 s later; `adb devices` empty;
      `.orchestra/DEVICE_RELEASED` written.
- [x] Focused self-review diff vs `.orchestra/PATCH_BASE` (only 2 source files + openspec notes).
- [x] Write proposal/tasks/DOCS_DELTA/QA_REPORT/PROGRESS/STATUS with honest scope limits.
