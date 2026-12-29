# Tasks - docs-rereview3-fw12e

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md` and project `AGENTS.md`.
- [x] Read `openspec/changes/fixer-rereview3-fw12e/DOCS_DELTA.md` and re-verify the
      integrated source (`AudioFocusController.kt`, `PlaybackService.kt`) for foreground
      eligibility, `onPlaybackIntentRevoked`/`revokePlaybackIntentWhilePaused`, direct
      timeline-switch hold clears, NextQueue/switch/Cast-handback bridging and the 15 s
      safety timeout.
- [x] Update the `playback/PlaybackService.kt` Responsibilities and Notes in
      `docs/CODE_MAP.md`; update the `playback/AudioFocusController.kt` entry.
- [x] Update the `PlaybackService.kt` and `playback/` resilience `AudioFocusController`
      summaries in `AGENTS.md`.
- [x] Checked `docs/FEATURES.md`: no existing behavior claim requires correction (the
      referenced "Foreground continuity across background queue switches" bullet is absent
      in the inherited file); no change made.
- [x] One focused self-review vs `.orchestra/PATCH_BASE` (docs only, no stray edits).
- [x] Run the default shared one-slot compile gate (`:app:compileGithubDebugKotlin`; its
      internal `gradlew --stop` under the slot is the stop-after-gate; no manual stop).
- [x] Write `DOCS_DELTA.md` and `STATUS` (`DONE docs-rereview3-fw12e`).
