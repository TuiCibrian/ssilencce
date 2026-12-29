# Tasks — fixer-video-review-fw12d

- [x] B2: add `GifPreflight` GIF metadata/frame/allocation checker with 32-entry cache
- [x] B2: validate GIFs on import/restore and before `ImageDecoder`/`Movie` decode (legacy clips included)
- [x] B2: add `SongVideoImportResult.UnsafeGif` + `song_video_unsafe_gif` picker feedback
- [x] B3: add accessible 48 dp zoom/pan controls, preview state description/live region/custom actions bound to draft state
- [x] F3: move Done persistence to application-lifetime IO scope, resume pending save across config change, error feedback
- [x] F4: enforce 512 KiB UTF-8 config write cap without altering prior file/cache; return Boolean and handle at callers
- [x] F6: volatile immutable snapshot + revision publish, lock-free `config()`, IO loaded helpers, mutations load-before-mutate
- [x] F6: crop editor waits for loaded transform off-main; actions await loaded config
- [x] Add English strings next to existing song-video strings (base `values/strings.xml` only)
- [x] Write proposal/tasks/DOCS_DELTA/STATUS
- [x] Format every touched Kotlin file with project ktlint
- [x] Shared three-flavor compile gate green (`github`/`fdroid`/`playstore`)
- [x] Focused self-review vs `.orchestra/PATCH_BASE`
