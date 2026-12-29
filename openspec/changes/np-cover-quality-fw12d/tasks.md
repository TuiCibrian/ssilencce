# Tasks

- [x] Inspect existing cover request paths (AudioCoverFetcher, ImageFragment, lock screen, mini players, CoverProvider, CoilBitmapLoader, blur backdrop, Aurora palette) and record root causes.
- [x] Prepare off-device fixture (1400x1400 embedded APIC MP3) and debug-only cover-quality instrumentation/log probe.
- [x] Recover/verify complete populated QA baseline (own newest premeasurement baseline raw-exact restored twice, undo archive preserved, logical/raw/hash/count checks, sync) and document proof in QA_REPORT.
- [x] Measure before state on the silent `ssilencce-mcp` emulator (720x1640, density 2.0); captured logs and screenshots under `runtime/verify/results/run12-fw12d/cover-quality/`.
- [x] Prefer full embedded APIC / configured folder cover for large requests in `AudioCoverFetcher`; MediaStore thumbnail only for small thumbnails or fallback; enlarge Deezer fallback for large requests.
- [x] Add shared crisp cover request policy (ARGB_8888, software, no RGB_565, no crossfade, artwork+size cache keys) and apply to Now Playing pages, lock-screen cover/wallpaper, Compose mini-player and legacy ImageView helpers.
- [x] Bound wallpaper/backdrop requests and remove `Size.ORIGINAL` cover decodes.
- [x] Version `CoverProvider` cache files, prune obsolete entries, and pin notification bitmap loader to explicit 1024 px ARGB_8888.
- [x] Re-measure after state with the same fixture; save before/after screenshots and logged numbers in `QA_REPORT.md`/`DOCS_DELTA.md`.
- [x] Remove debug-only instrumentation from source (probe retained only in saved measurement APKs).
- [x] Format every touched Kotlin file with project ktlint.
- [x] Run shared two-slot build gate for `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`.
- [x] Restore exact baseline, remove own fixture, guest sync, graceful `mcp-emulator.ps1 stop -KillEmulator`, verify actual emulator/qemu exit after 21.5 s, write `.orchestra/DEVICE_RELEASED`.
- [x] Self-review diff vs `.orchestra/PATCH_BASE`; write `DOCS_DELTA.md` and `STATUS` DONE.
