# avatar-crop-load-fw12f QA report

Date: 2026-12-21. Worker: avatar-crop-load-fw12f (own worktree, own measurement APK). Device lease granted in
`.orchestra/DEVICE_LEASE.md`; released in `.orchestra/DEVICE_RELEASED`.
All evidence is under `runtime/verify/results/run12-fw12f/avatar-crop-load-fw12f/` (raw evidence excluded from patches).

## Environment

- AVD `ssilencce-mcp`, serial `emulator-5554` (every adb call used `-s emulator-5554` after AVD identity check),
  Android 16 / API 36 x86_64, silent run (`-no-audio`, default GPU, `-no-snapshot -no-boot-anim`); NO SOUND mute
  (`STREAM_MUSIC` volume 0 + muted) applied before launch and after every relaunch.
- Own measurement APKs built through the shared gate (`:app:assembleGithubDebug`):
  - baseline build (before fix): `ba6a03aa96c1b7401ecf60a62133e2684ee897a00d90503fa9dea5fd9bb92fc6` (later rebuilt source-identical baseline `fbb6d3344c08ab7a59f9fb19755a235c6b281f1274a80f25775743ac08c8dc15`, both failed the same way); diagnostic-log build `caeebd24961dcd2553e1a18352f53dbf1939bfe7d7e495702d44deed06b7a862` (showed root cause).
  - fixed build: `ec008d16c76dc7304ba95c6ea6f6c6932bd8a8f772b7f33293723b2c81f4ff81`.
  - installed `-r` only; no uninstall/clear/wipe at any time.

## Baseline capture and validation (before any mutation)

- Complete raw app data tar `evidence/original-baseline-app-data.tar` (shared_prefs/databases/files incl. DB/WAL/SHM):
  sha256 `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799` (1,362,944 bytes, 30 files, 6 dirs);
  tree manifest `evidence/original-baseline-tree-manifest.txt` sha256 `d504f9338a4d09775b745ecfbc234487e954a86d8ab23378975e2f6e3eef8b12`.
- Populated baseline verified: `NamedQueueEntity=11`, `NamedQueueItemEntity=129`, `PlaylistEntity=2`,
  `HistoryEntity=56`, `PlayCountEntity=52`, `PlayEventEntity=220`, `SongEntity=4`; MediaStore audio rows=58,
  MediaStore images rows=149; `setup_wizard_completed=true`; prefs raw sha256
  `04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182`; logical ordered rows sha256
  `c1fc398a94eb4f887ed7a01cff563861f0d4642911c943d1f4d1f3f7be17760d`, full dump sha256
  `992c938e81f25b96268bc3d653f316681e48402f604bcb1ce87e26aef522d8a8`.

## Root cause reproduced on the emulator (same picker path + logcat)

- Path: Home > Profile > Edit profile > Change photo > system photo picker (`com.google.android.photopicker`) > first
  photo (`/storage/emulated/0/screen.png`, picker URI `content://media/picker/0/com.android.providers.media.photopicker/media/417`).
- Baseline result: `ImageCropActivity` opened and immediately finished (`RESULT_CANCELED` + `EXTRA_LOAD_FAILED=true`);
  the edit sheet showed "Couldn't open the selected image." (`screenshots/before-07-immediate.png`,
  `evidence/before-08-after-pick2.txt`; baseline `evidence/before-13-baseline-repro2-logcat.txt` shows the crop activity
  starting at 11:16:49.388 and `app-request` finish at 11:16:49.717 with no app error log because the failure path was silent).
- Diagnostic build logcat (tag `ImageCropProcessor`, `evidence/before-14-silentlog-test-logcat.txt`):
  `E ImageCropProcessor: bounds open returned null uri=content://media/picker/0/com.android.providers.media.photopicker/media/417`.
- ROOT CAUSE: `ImageCropProcessor.decodeBounded` used `resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(input,
  null, bounds) } ?: return null`. `BitmapFactory.decodeStream` returns `null` by contract in `inJustDecodeBounds` mode (it
  only fills bounds), so `use` returned `null` and the outer elvis treated the successful bounds probe as a failed stream;
  `decodeBounded` returned `null` silently for every image and every crop entry point. The picker URI read grant itself
  worked on the emulator. (A diagnostic build that added a log after the bounds decode ran successfully twice, confirming
  the exact offending nullability branch.)
- Additional hardening applied in the same shared launch/decode path as requested by the brief:
  - `ImageCropActivity.intent` now puts the source URI in `Intent.data` + `ClipData` (`newRawUri`) with
    `FLAG_GRANT_READ_URI_PERMISSION` (legacy String extra kept as fallback) so picker/`GetContent`/`OpenDocument` grants reach
    the crop activity on OEM/HyperOS pickers too; `onCreate` reads `intent.data` first.
  - API 28+ bounded `ImageDecoder` decode (`ALLOCATOR_SOFTWARE`, target sample size from `ImageInfo.size`, platform EXIF
    orientation, HEIC/AVIF/large images) with the repaired sampled `BitmapFactory` + EXIF fallback for API 26-27 or
    incompatible sources; open/bounds/decode failures are logged under `ImageCropProcessor`; genuinely undecodable files
    still return `null` and reach the existing `image_crop_load_failed` feedback.

## Implementation

- Touched files (only these): `app/src/main/java/com/ssilencce/ui/screen/imagecrop/ImageCropActivity.kt`,
  `app/src/main/java/com/ssilencce/ui/screen/imagecrop/ImageCropProcessing.kt`.
- Formatted with project `scripts/ktlint.ps1 format`; `scripts/ktlint.ps1 check` passed on both files.
- Shared build gate:
  `& ./.orchestra/build-gate.ps1 -Tasks @(':app:compileGithubDebugKotlin', ':app:compileFdroidDebugKotlin', ':app:compilePlaystoreDebugKotlin', ':app:assembleGithubDebug')`
  -> `BUILD SUCCESSFUL in 2m 53s`, `[build-gate] exit=0` (github, fdroid, playstore compiled; own Debug APK produced).
- One focused self-review of the diff vs `.orchestra/PATCH_BASE`: no unrelated edits, no debug code, no version/test/
  metadata/translated-string edits; decode remains off main thread (existing `Dispatchers.IO`) and bounded.

## After-fix system photo picker proofs (fixed APK `ec008d16...`)

| Entry point | Steps | Result / evidence |
| --- | --- | --- |
| Avatar | Home > Profile > Edit profile > Change photo > system picker > first photo (`screen.png`) | Crop & adjust opened with image preview (`screenshots/after-02-avatar-crop-open.png`, `evidence/after-02-avatar-crop-open.txt`, logcat `evidence/after-02-avatar-logcat.txt`); Done created `cache/image_crops/crop_661584058830684522.jpg` (12,211 bytes); Save stored `files/profile/avatar.jpg` (12,114 bytes) and Profile displayed it (`screenshots/after-04-avatar-saved.png`). |
| Playlist cover (create) | Home > Playlists > New playlist > cover > Choose image > system picker > `screen.png` | Crop & adjust opened (`screenshots/after-10-playlist-crop-open.png`, logcat `evidence/after-10-playlist-logcat.txt`); Done created `cache/image_crops/crop_814915568185571559.jpg` (30,266 bytes) and dialog preview updated (`screenshots/after-11-playlist-crop-done.png`); dialog cancelled (no playlist created). |
| Playlist cover (edit) | Playlists > Q5 Sync More > Edit playlist > cover > Choose image > system picker > `screen.png` | Crop & adjust opened (`screenshots/after-16-edit-playlist-crop-open.png`, logcat `evidence/after-16-edit-playlist-logcat.txt`); Done created `cache/image_crops/crop_9207491144057927703.jpg` (30,266 bytes) and preview updated (`screenshots/after-17-edit-crop-done.png`); dialog cancelled (no data change). |
| Artist image | Artists > long-press Alpha Artist > More options > Set Artist image > system picker > `screen.png` | Crop & adjust opened (`screenshots/after-24-artist-crop-open.png`, logcat `evidence/after-24-artist-logcat.txt`); Done stored `files/custom_artist_images/#12077618249#Alpha Artist.jpeg` (323,400 bytes) and returned to Artists (`screenshots/after-25-artist-crop-done.png`). |

After-fix logcats contained no `ImageCropProcessor` error/exception lines for any of the four picker paths.

## Restoration and device release

- Exact baseline restored with `tools/restore-baseline.ps1`: app force-stopped, remote `shared_prefs databases files`
  replaced from the original baseline tar, guest `sync` executed; crop cache files removed; app not running.
- Raw capture after restore is byte-identical to the original archive: `evidence/restored-app-data.tar` and
  `evidence/post-restore-app-data.tar` sha256 `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799`;
  manifest sha256 `d504f9338a4d09775b745ecfbc234487e954a86d8ab23378975e2f6e3eef8b12`; all 30 device per-file hashes match the
  baseline manifest (`evidence/restored-device-file-hashes-fixed.txt`).
- Logical verification (`evidence/restored-logical-summary.txt`, `evidence/post-restore-logical-summary.txt`,
  `evidence/restored-restore-summary.txt`): ordered rows sha256 `c1fc398a94eb4f887ed7a01cff563861f0d4642911c943d1f4d1f3f7be17760d`
  and full dump sha256 `992c938e81f25b96268bc3d653f316681e48402f604bcb1ce87e26aef522d8a8` match the original; all table counts match.
  MediaStore audio rows 58 / images rows 149 normalized hashes match the original (`evidence/post-restore-mediastore-summary.txt`,
  `evidence/post-restore-mediastore-images-summary.txt`); prefs raw sha256 matches; `settings-secure` and `settings-system`
  identical; `settings-global` differs only in ephemeral `Phenotype_boot_count` (129->130); appops modes identical
  (timestamps only). `/sdcard/Music` real files identical (only `.thumbnails` mtime moved due to photo picker thumbnails).
- Graceful stop with own serial-targeted helper copy (`tools/mcp-emulator.ps1 stop -KillEmulator` via `tools/stop-final.ps1`):
  MCP stop trampoline + own tcp:8080 forward removal + `emu kill`; actual `emulator.exe`/`qemu-system-x86_64` processes exited
  at `2026-12-21 11:35:47.999` after 18 s (`evidence/final-stop-log.txt`); `adb devices` empty, no processes/forwards remain.
- `.orchestra/DEVICE_RELEASED` written with proof paths and hashes. Fixed measurement APK `ec008d16...` remains installed on
  the AVD with baseline app data restored (no uninstall/clear performed).

## Limitations / not claimed

- No physical POCO/HyperOS device was available or operated; the emulator is AOSP API 36 Google APIs. The grant-propagation
  hardening targets OEM picker behaviour but was validated only by code path + emulator run.
- `GetContent` fallback and file-manager/`OpenDocument` pickers share `ImageCropContract`, `ImageCropActivity.intent` and
  `ImageCropProcessor.decodeBounded` with the proven photo-picker entries; they were not separately device-exercised in this
  bounded pass.
- The genuinely-undecodable-file path still returns null and reports `image_crop_load_failed` by code inspection; no synthetic
  corrupt-file picker case was run.
- Gestures, rotation/process recreation and final QA chunks were not re-run here (not required for this fix brief).
