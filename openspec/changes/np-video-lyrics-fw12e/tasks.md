# Tasks — np-video-lyrics-fw12e

- [x] Read baseline video/lyrics implementation and identify scrim, mask, lyrics and overlay paths.
- [x] Aurora soft top/bottom video backdrop gradients (no uniform scrim, no lyrics mode) + text/icon shadows.
- [x] Legacy scrim soft top/bottom surface-color gradients, legacy text shadows, hide Full cover/Gradient masks under fullscreen video.
- [x] Fullscreen lyrics overlay: transparent over video, hide underlying player chrome, soft top/bottom gradients for controls/transport.
- [x] Three-line video lyrics composable: synced current/prev/next + translation, unsynced short scrollable block, local pills/shadows.
- [x] Tap-to-expand full list over local dark backdrop, ~4 s auto-collapse with interaction/scroll/selection restart timer.
- [x] Accessibility: current line announcement/read, expand/collapse action labels/state, Back collapses, reduce-motion respected.
- [x] Wire inline and fullscreen lyrics surfaces; keep normal lyrics UI unchanged when no video / In cover mode.
- [x] English strings in values/strings.xml only.
- [x] Format touched Kotlin/KTS files; shared three-flavor compile gate; `./gradlew --stop`.
- [x] Focused self-review vs `.orchestra/PATCH_BASE`; write DOCS_DELTA.md, QA_REPORT.md, STATUS.
- [ ] Device before/after screenshots + white/busy frame measurement — PENDING device lease (not granted; final QA).
