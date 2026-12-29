# Tasks — np-video-lyrics-v2-fw12g

- [x] 1. One-line synced view: 30sp ExtraBold white, `-0.01em`, centered, translation below when
      enabled, identical with chrome visible/hidden; remove reading variant and size/crossfade.
- [x] 2. Stronger tight/wide shadows (`.80/4dp`, `.65/26dp`) on line, translation and navigation
      list; no box/panel/stroke/scrim.
- [x] 3. Gaps draw nothing (real active index, no fallback, intro blank, no TalkBack empty-line
      announcement); navigation keeps a sensible anchor during gaps.
- [x] 4. Measured placement: free band above visible controls vs screen center; 250 ms animated
      (instant at animator scale 0); bounded height avoids controls/top-right button; landscape
      free area; legacy control bounds measured from real views; overlap fixed.
- [x] 5. Lyric/full-width >=160dp reserved-area tap opens navigation directly with chrome visible
      or hidden without revealing chrome; outside taps reveal/hide chrome without activating a
      control on the revealing tap.
- [x] 6. Navigation scroll/fling works across the whole list to the bottom bar; hidden chrome is
      inert for touch and TalkBack (Aurora + legacy); overlay order and consuming layer fixed.
- [x] 7. Navigation uses shared LyricsTopControls (three dots + close, no fullscreen button) at
      top-right; top-left close removed; Close/Back returns to one-line and restores previous
      chrome visibility; menu entries work and hold auto-hide; bottom bar, pill, seek,
      blur/vignette and long-press kept.
- [x] 8. Top-right show/hide lyrics button: persistent while lyrics hidden even with auto-hidden
      chrome, works on first tap; hide button follows chrome while lyrics shown; hidden without
      displayable lyrics (reactive); below legacy toolbar/quick-access; action row/menu in sync;
      one-line view has no three-dots/fullscreen/close row.
- [x] 9. Fullscreen-video lyrics surface removed; entry points use one-line/navigation; active
      fullscreen video while fullscreen lyrics open returns cleanly to inline; non-video
      fullscreen lyrics unchanged; dead English strings removed; no dead references.
- [x] 10. Plain lyrics over video keep scrollable block with new shadow, free-band height, same
      placement; tap opens navigation, drag scrolls only.
- [x] 11. Focused self-review of the 11-file delta (10 Kotlin files + `values/strings.xml`) vs
      `.orchestra/PATCH_BASE`; no new preference keys, Room schema, versions, tests, translated
      strings or maintained-doc edits.
- [x] 12. Serial one-slot gate flavor compiles (`compileGithubDebugKotlin`,
      `compileFdroidDebugKotlin`, `compilePlaystoreDebugKotlin`) and own `assembleGithubDebug` APK
      after final source (x86_64 split sha256 `623D376C…FA00`, universal `2A4BA955…A9A3`; the
      earlier `7DF516A5…64C9` build was used for the Aurora screenshots).
- [x] 13. Silent emulator proof: Aurora (a)–(i) and legacy Default (a),(b),(e) with 8 s+ blank
      synced line fixture, measured positions and before/after scroll from former controls area.
- [x] 14. Restore exact original raw+logical baseline/settings/library, remove owned fixtures,
      rescan, verify raw hashes + logical equality, guest sync, graceful helper stop with actual
      qemu exit, DEVICE_RELEASED proof.
- [x] 15. Collect per-flavor compile receipts through serial gates after emulator stop if logs
      are missing; complete QA_REPORT, DOCS_DELTA, STATUS exactly `DONE`.
- [x] 16. Root-cause fixes found during proof: over-video lyrics sheet drag lock
      (`AbsSlidingMusicPanelActivity.setVideoLyricsSheetDragLock` wired in `AbsPlayerFragment`) for
      item 6 scroll over the former controls area; legacy control bounds relative to the root's
      padded content box for item 4 centering.
