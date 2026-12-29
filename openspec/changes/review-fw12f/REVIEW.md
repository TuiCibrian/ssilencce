# REVIEW — review-fw12f (RUN 12 fw12f focused review)

- **Reviewer:** `review-fw12f` (read-only; no source/resource/build/maintained-doc edits, no
  builds, no device/emulator, no internal subagents).
- **Baseline tree:** `71e96c681b9aaf018f0b67edbae105a8e56e43c2` (per brief/context).
- **Delta:** 38 files (16 source/resource files, `values/strings.xml`, docs-sync files, two
  worker openspec folders, docs-sync openspec folder). No manifests, Gradle files, Room schema,
  version, tests or non-English strings changed.
- **Gate evidence reused:** `FULL5_INITIAL.json` (ExitCode 1) and
  `logs/fw12f-5task-20261221-131235.log`: `assembleGithubDebug`, `assembleFdroidDebug`,
  `assemblePlaystoreDebug` and `assembleGithubRelease -PallowDebugSigning=true` completed;
  `:app:lintGithubDebug` FAILED on one error after 8m27s.
- **Device:** none operated; archived worker evidence read and hashes rechecked.

## VERDICT: FAIL

**HIGH_COUNT: 1**

The wave is source-correct for both features on the reviewed paths, but the required
five-task gate is red: one Compose lint error blocks `:app:lintGithubDebug` (`abortOnError =
true`). One HIGH finding below is the exact blocker. MEDIUM/LOW observations are recorded
without expanding scope.

---

## HIGH

### H1 — `VideoNavigationLayout` uses `BoxWithConstraints` without reading its scope; lint gate fails

- **File/line:** `app/src/main/java/com/ssilencce/ui/screen/lyrics/VideoOverlayLyrics.kt:876`
  (`BoxWithConstraints(`), reported by lint at line 887 (closing brace).
- **Impact:** `:app:lintGithubDebug` fails with
  `Error: BoxWithConstraints scope is not used [UnusedBoxWithConstraintsScope from
  androidx.compose.foundation]`; the full five-task gate failed (exit 1) and cannot pass
  completion. Compilation and all three debug assemblies are green.
- **Repro:** `./gradlew :app:lintGithubDebug` (already recorded in the full gate log above);
  `VideoNavigationLayout` never reads `maxWidth`/`maxHeight`.
- **Minimum fix:** in `VideoNavigationLayout`, replace `BoxWithConstraints(` at line 876 with
  `Box(` (the children only use `BoxScope` alignment; the `BoxWithConstraints` import must stay
  because `SyncedNavigationLyrics` at line 534 still uses its constraints). No behavior change,
  no other files touched.

---

## MEDIUM (recorded, not blocking)

### M1 — Aurora auto-hide ignores fullscreen lyrics; closing fullscreen lyrics via system Back leaves chrome hidden

- **Files/lines:** `app/src/main/java/com/ssilencce/ui/screen/player/aurora/AuroraPlayerScreen.kt:227-264`
  (`videoChromeBlocked` at 250-258 omits `lyricsFullscreen`; effects at 227-249 do not reset
  `videoControlsVisible` when fullscreen lyrics closes); close paths
  `app/src/main/java/com/ssilencce/ui/component/base/AbsPlayerFragment.kt:1868-1872`
  (`handleLyricsFullscreenBack`) and `:1096-1114` (`NowPlayingAction.Lyrics`) do not emit
  `noteVideoChromeInteraction()`.
- **Impact:** with a fullscreen background video and inline lyrics visible, expanding fullscreen
  lyrics lets the underlying Aurora 4 s timer hide the player chrome (`videoChromeHidden=true`).
  Closing fullscreen lyrics through the collapse/close buttons resets it (those emit
  `videoChromeInteraction`), but system Back / the Lyrics action returns to Now Playing in the
  hidden state (Title - Artist + 2 dp progress + reveal tap catcher) instead of controls shown.
  Recoverable with a tap; the fullscreen surface itself is unaffected.
- **Minimum fix if this area is touched:** include `lyricsFullscreen` in `videoChromeBlocked`
  and reset `videoControlsVisible`/tick in an effect keyed on `lyricsFullscreen` becoming false.

### M2 — Aurora: enabling TalkBack/touch exploration while controls are already hidden does not reveal; faded controls stay in semantics

- **Files/lines:** `app/src/main/java/com/ssilencce/ui/screen/player/aurora/AuroraPlayerScreen.kt:250-264, 703-728`;
  compare legacy `app/src/main/java/com/ssilencce/ui/screen/player/video/VideoChromeAutoHide.kt:395-408`.
- **Impact:** `touchExplorationEnabled` only blocks future auto-hide; if controls hid first and
  touch exploration is then enabled, the hidden state stays, the reveal tap catcher has no
  semantics/click action, and the chrome behind `graphicsLayer { alpha = 0f }` remains in the
  semantics tree for TalkBack focus. Legacy reveals immediately when touch exploration turns on.
  Primary flow (TalkBack enabled before use) keeps controls visible and was device-checked.
- **Minimum fix if touched:** when `touchExplorationEnabled && !videoControlsVisible`, set
  `videoControlsVisible = true`; optionally clear semantics on the faded content while hidden.

---

## LOW (recorded)

- **L1 — Legacy Default-player reading lyrics overlap bottom XML chrome** (worker-reported,
  `AbsPlayerFragment` legacy hidden/reading overlay vs XML controls). Visual only; legacy
  reading layout was not restyled; user POCO check.
- **L2 — Hidden title suppression uses `lyricsVisible` in Aurora/legacy but `hasLineLyrics` in
  fullscreen video lyrics** (`AuroraPlayerScreen.kt:705`, `AbsPlayerFragment.kt:1785` vs
  `InlineLyricsFullscreen.kt:305-310, 403`). With lyrics panel visible but no line lyrics
  (loading/none/plain), Aurora/legacy hidden state shows only the thin progress without the
  Title - Artist line. Minor inconsistency.
- **Known test limits (not defects found):** API < 31 radial vignette, legacy styles other than
  Default, legacy navigation/selection and system Back closing navigation were not device
  exercised; code paths were inspected and are guarded as described. Legacy reading overlap
  above is the only visual limitation reported.

---

## Verified OK (no finding)

- **Crop — URI grant/ownership:** `ImageCropActivity.intent` puts the source URI in `data` +
  `ClipData.newRawUri` + `FLAG_GRANT_READ_URI_PERMISSION`; `onCreate` reads `data` first and
  keeps the legacy String extra fallback; every entry point goes through
  `ImageCropContract -> ImageCropActivity.intent`. After-fix system-picker logcats for avatar,
  playlist create/edit and artist image show the crop activity started with `dat=content://...`,
  `clip={text/uri-list ...}` and `flg=0x1`, with zero `ImageCropProcessor` error lines.
- **Crop — decode:** API 28+ `ImageDecoder` (`ALLOCATOR_SOFTWARE`, target sample size from
  `ImageInfo.size`, platform EXIF) returns directly; API 26-27/fallback `BitmapFactory` fixes
  the bounds-probe null bug, samples, reads EXIF and applies orientation only on that path
  (EXIF applied once). Decode/export run in `withContext(Dispatchers.IO)`; failures/stream-null/
  invalid bounds are logged and return null (existing `LoadFailed` feedback); export bounds
  quality/size as before. Evidence: baseline logcat shows the reproduced
  `bounds open returned null`; after-fix logcats clean; restored raw tar hash
  `7960f2e0...7799` equals the original.
- **NP — auto-hide/timer/tap:** 4 s `VIDEO_CHROME_AUTO_HIDE_MS`, 200 ms fade with
  `areAnimatorsEnabled`/`ANIMATOR_DURATION_SCALE` check (instant at scale 0) and a
  ContentObserver that unregisters; interaction resets via window touch proxy/Compose touch
  observer/seek hooks/gesture wrapper; holds for menus (overflow flag + window focus),
  repeat/stepper modals, seek drags, pointer down, lyrics navigation, window unfocused and
  touch exploration; hidden tap catcher consumes at `PointerEventPass.Initial` on down so no
  control triggers; hidden state shows 13sp SemiBold shadowed `Title - Artist` + 2 dp progress
  (karaoke: current line + progress); legacy controller restores alphas/unregisters listeners/
  cancels handler callbacks on destroy.
- **NP — visuals/lyrics/navigation:** reading mode 26sp ExtraBold current, 17sp SemiBold 60 %
  neighbours, -0.01em, double soft shadow, no pills/box; karaoke 30sp ExtraBold current line
  only (+ optional translation); navigation list current full alpha / adjacent 60 % / farther
  40 %, tap-line seek (`start - offset`), long-press selection, close top-left, play/pause +
  title + 2 dp progress, Back-to-current pill, `BackHandler`, `RenderEffect` ~10 dp blur on
  API 31+ and 10-28 % radial vignette on API < 31, light local top/bottom gradients; no
  global dark scrim in video lyrics; over-video inline overlay hosted full-screen for Aurora
  and legacy; non-video/InCover paths unchanged.
- **Lifecycle/constraints:** observers/listeners/ContentObserver/Handler callbacks are paired
  and disposed; no polling; new strings only in `values/strings.xml`; no permission, dependency,
  schema, version, test, README, metadata, contributor or translated-string changes.
- **Evidence:** six NP screenshots exist with SHA-256 matching the report; both workers'
  restored app-data tar hashes match their originals; logical ordered-row/full-dump hashes
  match. All three debug assemblies and the debug-signed release assembly completed in the
  full gate log; only lint fails (H1).
