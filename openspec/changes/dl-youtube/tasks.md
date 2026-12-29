# dl-youtube tasks

- [x] NewPipeExtractor latest stable via JitPack, github/fdroid only (`libs.newpipe.extractor`)
- [x] `OkHttpDownloader` over the app HTTP stack (desktop UA fallback, existing cache rules)
- [x] `match`: `youtubeMusicUrl` fast path verified ±10 s, else YTM Songs → Videos + ISRC search, weighted scoring, confident gating, top-3 candidates
- [x] `resolveUrl`: youtube.com / youtu.be / music.youtube.com / shorts links → candidate + suggested metadata (square cover where the host supports it)
- [x] `audioStream`: best audio-only stream (m4a preferred, then opus/webm), progressive HTTP only; `previewStream` returns the same pick (caller stops at 15 s)
- [x] Real binding in `src/downloads` `downloadsKoinModule()`; transcoder/manager placeholders untouched
- [x] Compile gate: github + fdroid + playstore Kotlin compile green
- [x] One focused self-review of own diff (no debug code, no unrelated edits)
- [ ] Runtime acceptance (10 known songs match confidently |diff| ≤ 3 s; ambiguous → 3 candidates) — needs device/network QA at integration, not run here per protocol
