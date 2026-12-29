# PROGRESS — fixer-drag-fw12e1 (final)

- Inherited tree: 492e96e9 (6 fw12e features) frozen; applied original
  `queue-drag-start-fw12e.patch` (2 source files + original openspec notes preserved), 3-way merged
  `QueueScreen.kt` cleanly against the current 6-feature tree.
- Retained QA evidence/detector verified against raw frames: BEFORE -49 px constant; failed AFTER
  first compact +14 px, picked `Sub Two C` absent i=57..84, returns after cancel.
- Root causes fixed: (1) single-row compensation `graphicsLayer` was inside
  `clipToBounds().animateContentSize`, clipping the lifted compact row away once height settled;
  (2) `LazyListItemInfo.offset` omits top content padding (8 dp=10.5 px) while pointer is in
  LazyColumn viewport; (3) drag detector applies only over-slop movement first (3.5 px here)
  while compensation assumed zero drag delta. Fix wraps the clip with the compensation layer,
  converts row geometry to viewport coordinates via shared `QueueListTopPadding`, tracks
  `dragPressViewportY` at DOWN and anchors with `dragPressViewportY + touchSlop`.
- Source delta vs PATCH_BASE: only `ui/screen/queue/QueueScreen.kt` and
  `ui/screen/queue/QueueReorderDrag.kt` (KDoc) + openspec notes; ktlint format/check exit 0.
- Shared 1-slot gate: playstore OOM retry green; final combined 3-flavor gate BUILD SUCCESSFUL
  exit 0; `:app:assembleGithubDebug` gate BUILD SUCCESSFUL exit 0; gate handled internal
  `gradlew --stop`, no manual stop. Own x86_64 APK sha256
  `22a2c3eacebbed29545eb0dc5d70905c49476df8d3d9960a231e10cfe625e211`.
- Device retest (1 case, failed case only): fresh complete populated baseline captured/verified
  (ordered `c9d0245e`, logical `85a97713`, 11 queues/129 items/2 playlists/56 history/52 counts/
  220 events/58 MediaStore); installed -r; silent `after-nonactive-top` pickup -> first compact
  frame y=296.0 error 0.0, all 46 compact frames i=38..83 anchored 296.0 score >=0.995, zero
  missing frames, row visible through cancel; compact 38 px (29 dp) pitch preserved.
- Exact baseline restored + synced; tree/file hashes/ordered/logical/raw re-extract/settings/
  audio/MediaStore all equal baseline; own fixtures cleaned; emulator stopped gracefully, exited
  20.9 s later; `adb devices` empty; `.orchestra/DEVICE_RELEASED` written.
- Final STATUS written after all proof.
