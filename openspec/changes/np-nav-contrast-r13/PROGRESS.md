# np-nav-contrast-r13 progress

- 2026-12-28 08:30–08:45: Read protocol/brief; located over-video Navigation styling in
  `VideoOverlayLyrics.kt` (synced Navigation non-current alphas `.60/.40`, shadow alpha scaled
  by fill alpha). Applied change: `.86/.70` alphas, dedicated `.95/.82` soft local shadow for
  non-current synced Navigation lines/translations via `VideoLyricLine(shadowAlpha)`; current
  line/one-line/plain/in-cover/non-video unchanged. Built off-device contrast model (no
  `DEVICE_LEASE.md` granted, no emulator used). Formatted touched Kotlin with ktlint.
- 2026-12-28 08:45: Compile gate Github debug Kotlin passed (`BUILD SUCCESSFUL in 5m 26s`).
- 2026-12-28 08:57: Compile gate Fdroid debug Kotlin passed (`BUILD SUCCESSFUL in 5m 5s`).
- 2026-12-28 09:08: Compile gate Playstore debug Kotlin passed (`BUILD SUCCESSFUL in 4m 52s`).
  Three-flavor compile green; REPORT updated; final self-review done; STATUS written.
