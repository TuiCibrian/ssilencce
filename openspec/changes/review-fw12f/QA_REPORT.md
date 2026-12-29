# QA_REPORT — review-fw12f (review-only evidence checks)

No builds, devices, emulators or source edits were performed by this reviewer. Evidence was
read from `C:\Users\geode\Documents\Repos\ssilencce-orchestra\qa-artifacts\fw12f\` and the
full-gate log; hashes were recomputed locally where files were available.

## Gate evidence

- `FULL5_INITIAL.json`: ExitCode 1, tasks `assembleGithubDebug`, `lintGithubDebug`,
  `assembleFdroidDebug`, `assemblePlaystoreDebug`,
  `assembleGithubRelease -PallowDebugSigning=true`.
- Log `logs/fw12f-5task-20261221-131235.log`: all three debug assemblies and the release
  assembly completed; `:app:lintGithubDebug FAILED` with
  `VideoOverlayLyrics.kt:887: Error: BoxWithConstraints scope is not used
  [UnusedBoxWithConstraintsScope]` (one error; 3467 warnings/28 hints). BUILD FAILED in 8m27s.

## NP screenshots (hashes recomputed, all match the worker report)

- `01-controls-shown.png` 146,728 B `53be87f7...d5ad`
- `02-auto-hidden.png` 138,412 B `9f192819...ebc8`
- `03-reading.png` 186,333 B `d8e8111f...2d69`
- `04-karaoke-hidden.png` 157,399 B `56b65941...1d95`
- `05-navigation.png` 319,985 B `5b728471...59db`
- `06-back-to-current.png` 282,824 B `ad772c98...0d20a`

## Crop evidence

- Baseline diagnostic logcat contains
  `E ImageCropProcessor: bounds open returned null uri=content://media/picker/.../417`.
- After-fix logcats (`after-02-avatar`, `after-10-playlist`, `after-16-edit-playlist`,
  `after-24-artist`) show `ImageCropActivity` starts with `dat=content://...`,
  `clip={text/uri-list ...}` and `flg=0x1`; `ImageCropProcessor` lines = 0 in all four.
- Restored raw tar hashes: `restored-app-data.tar` and `post-restore-app-data.tar` both
  `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799` (equals original).

## NP evidence

- Restored and original app-data tar hashes both
  `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799`.
- `restored-logical-summary.txt`: ordered rows `c1fc398a...760d`, full dump
  `992c938e...a8a8`, table counts 11 queues / 129 items / 2 playlists / 56 history /
  52 playcounts / 220 events / 4 songs, matching the original baseline.
- Worker reports state actual emulator/qemu exit and `.orchestra/DEVICE_RELEASED`; reviewer did
  not operate the device.

## Review result

See `REVIEW.md`: `VERDICT: FAIL`, `HIGH_COUNT: 1` (H1 lint gate failure). Two MEDIUM and two
LOW observations recorded without expanding scope.
