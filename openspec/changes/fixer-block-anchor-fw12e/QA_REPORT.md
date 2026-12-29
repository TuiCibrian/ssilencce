# QA_REPORT — fixer-block-anchor-fw12e

Worker: `fixer-block-anchor-fw12e` (bounded FW12e source fixer, own worktree
`C:\Users\geode\Documents\Repos\ssilencce-wt\fixer-block-anchor-fw12e`).
Own evidence root: `runtime/verify/results/run12-fw12e/block-anchor-fixer/`
(`tools/`, `baseline/`, `evidence/`, `final-verification/`, `apk/`; excluded from patches).
No maintained docs, versions, tests, strings, preferences, Room schema or contributor files edited.
Source delta vs seeded tree: `QueueScreen.kt` (+33/-8) and `QueueReorderDrag.kt` (+6).

## 1. Implementation summary and root causes

1. **Block anchor bounce (reported failure).** Block-dragged selected rows (`blockDraggingThisRow`)
   already receive an explicit `graphicsLayer` translation reading `listState.layoutInfo` at draw
   time to cancel the anchor row's layout offset (`blockDragAnchorInitialTop - anchorTop`). During
   block drag `queueRowsAnimatePlacement` is true, so every row also received
   `Modifier.animateItem(placementSpec = tween(220))`; Compose's lazy item animator adds its own
   `placementDelta` lag for layout-offset changes, double-compensating the anchor change during the
   180 ms compaction/anchor-scroll handoff. Fix: pass `Modifier` instead of `animateItem` for
   `blockDraggingThisRow` rows while `blockDragActive`; all other rows, single-row reorderable drags,
   drop/reveal placement animation (re-enabled on `blockDragActive=false`/`holdQueueRowAnimation`)
   keep existing behavior.
2. **Block-drop reveal (found measuring the blocked true-block drop/reveal variant).**
   `LaunchedEffect(dropRevealRequest)` captured the pre-drop `displayQueue`/`queueContentOffset`.
   Block drags have no `previewQueue`, and `moveQueueBlock` publishes asynchronously; at +220 ms
   the stale order resolved the dropped anchor at its old index 0 and scrolled to item 1 instead of
   the dropped block's new slot. Fix: `QueueDropReveal` carries an optional `originOrder` snapshot;
   block `onDragEnd` passes the pre-drop displayed key order; the reveal effect reads latest
   preview/display order, queue content offset and bottom inset through `rememberUpdatedState` and
   waits up to `QUEUE_DROP_REVEAL_ORDER_WAIT_MS = 1200 ms` for the published order to change before
   resolving the dropped key and scrolling to its new slot. Single-row reveal (preview order) and
   no-op/failure fallback are preserved.

## 2. Build, format, APKs (all through shared one-slot gate)

- ktlint (`scripts/ktlint.ps1 format` + `check`) on `QueueScreen.kt` and `QueueReorderDrag.kt`:
  exit 0 after final source edit (temporary duplicate local `latestDisplayQueue` compile error was
  fixed by unique reveal state names before the final green build).
- Shared gate logs: `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\fixer-block-anchor-fw12e.log`.
  - Initial combined 3-flavor compile: github/fdroid compiled, playstore OOM; retry gate
    `:app:compilePlaystoreDebugKotlin` BUILD SUCCESSFUL; combined gate
    `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin :app:compilePlaystoreDebugKotlin :app:assembleGithubDebug`
    BUILD SUCCESSFUL exit 0.
  - After the bounded reveal fix, shared gate all 3 flavor compiles +
    `:app:assembleGithubDebug` BUILD SUCCESSFUL in 1m 4s, exit 0 (gate performed its own internal
    `gradlew --stop`; no manual stop).
- **Measurement APK v1** (anchor fix only): `apk/measurement-x86_64-v1-anchor-only.apk` =
  `ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`, 71,791,831 B, SHA256
  `29212e1847b215bf8af1757ada947807c2bda0615fe1a3410333ff47b9d9ac3d`.
- **Measurement APK v2** (final source: anchor fix + bounded drop-reveal wait):
  `apk/measurement-x86_64.apk`, 72,489,158 B, SHA256
  `c0ab84f9a74d3fb755fb6a0d002bf07a64b59b75ca4c52e1bb7862039528d74c`.
- Installed with `adb -s emulator-5554 install -r` only (no uninstall/clear/wipe) over the populated
  baseline; device `base.apk` sha256 matched each time (`evidence/device-apk-sha256.txt`,
  `evidence/device-apk-sha256-v2.txt`, `evidence/install-measurement*.txt`).

## 3. Device lease, NO SOUND, baseline

- Sole silent lease `.orchestra/DEVICE_LEASE.md`; only AVD `ssilencce-mcp` on verified
  `emulator-5554` (`adb -s emulator-5554` for every call; own serial-targeted helper copy
  `tools/mcp-emulator.ps1`). AVD identity verified before start/capture/restore/stop (`emu avd name
  = ssilencce-mcp`, `ro.boot.qemu.avd_name=ssilencce-mcp`, `ro.kernel.qemu=1`,
  `ro.serialno=EMULATOR37X1X11X0`, Android 16/API 36, 540x1200 @ 210 dpi).
- Emulator launched by own helper with `-avd ssilencce-mcp -no-snapshot -no-boot-anim -no-audio`,
  default GPU (no swiftshader/angle/no-window); `cmd audio set-volume 3 0` + `cmd audio adj-mute 3`
  before launch, before/after playback and before stop (`final-audio-mute.txt`:
  `AudioManager.getStreamVolume(3) -> 0`, `STREAM_MUSIC Muted: true`). PC audio/physical device/main
  repo/user Music/forbidden IDs never touched; no downloads performed.
- **Complete populated baseline captured before any app mutation** (`baseline/`):
  - raw app-data tar `baseline/app-data.tar`: 1,362,944 B, 30 files, SHA256
    `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799`; tree 36 lines;
  - ordered logical rows SHA256
    `619301da9f0261f4b58dc3a02b36680e73d2d6b46c083a73a7ff65aca25ee7d5`; device sqlite3 logical
    dump 62,708 B SHA256
    `a9a3c2ca4e4458bff0bc91aff726cef6032176d90465a4cbcc9f1a370d8d764e`; `integrity_check ok`;
  - population: NamedQueue 11, NamedQueueItem 129, Playlist 2, History 56, PlayCount 52,
    PlayEvent 220, MediaStore audio 58, setup complete (`active_named_queue_id=Sub Two`); non-empty
    expected baseline accepted before install.
  - Note: host-side `baseline/extracted/` was refreshed from the untouched `baseline/app-data.tar`
    after a host inspection opened the extracted DB copy read-write and checkpointed its WAL;
    `baseline/extracted-file-hashes.txt` was regenerated from that fresh extraction (30 files) and
    raw tar hashes never changed.

## 4. Measurement results (`evidence/`, recordings `*.mp4`, states `state-*.txt`)

Selection verification: the selection bar (`N selected`/`Cancel`) is a LazyColumn item at the top
of the queue; while scrolled to middle/bottom it is not composed and not present in the UI tree.
For middle/bottom every pair was selected at that scroll region, then the list was scrolled to the
top to positively verify the visible `2 selected` bar (state + screenshot saved), then scrolled back
to the target region and the drag was captured. No app selection semantics were changed.

| Group (APK) | UI selection proof | Picked title / handle / pointer | Compact-window result | Verdict |
|---|---|---|---|---|
| (1) True-block top `c1-block-top` (v1) | `state-c1-block-top-pre.txt`: `2 selected` (`Sub Two C`+`Sub Two B`), `Cancel` visible; selected screenshot `c1-block-top-selected.png` | `Sub Two B`, handle `(50,482)`, pointer y=496 | first compact i=42 y=496.5 (err +0.5 px); all 43 compact-window frames y=496.5, min/max err +0.5, **frame range 0.0 px**, 0 missing, min score 0.897 | **PASS** (was +54 px transient bounce) |
| (2) True-block middle `c1-block-middle` (v1) | `state-c1-block-middle-selected-top.txt`: `2 selected` (`QA M4A`+`QA FLAC`), `Cancel`; proof screenshot `c1-block-middle-selected-top.png` | `QA FLAC`, handle `(50,764)`, pointer y=778 | 46 compact-window frames all y=775.0 (err -3.0 px static all-caps glyph-template offset; **frame range 0.0 px**), 0 missing, min score 0.866 | **PASS** (no motion through compaction) |
| (3) True-block bottom `c1-block-bottom` (v1) | `state-c1-block-bottom-selected-top.txt`: `2 selected` (`Sunset`+`Sunrise`), `Cancel`; proof screenshot `c1-block-bottom-selected-top.png` | `Sunrise`, handle `(50,726)`, pointer y=740 | 45-frame compact window all y=736.0 (err -4.0 px static glyph-template offset; **frame range 0.0 px**); 44 frames score >=0.85, frame i=52 score 0.844 also at y=736.0 (3 frames <0.86 all same y) | **PASS** (no motion/missing row; one detector confidence dip noted) |
| (4) Block drop/reveal/autoscroll `c1-block-drop` (v2) | `state-c1-block-drop-selected-top.txt`: `2 selected` (`Sub Two A`+`Rock Two`), `Cancel`; proof screenshot `c1-block-drop-selected-top.png` | handle `(50,482)`, drag to edge y=885 held 0.4 s, released on compact row y=840 | before/after DB: block `[436,431]` (`Sub Two A`,`Rock Two`) moved from index 0 to 16 **exactly once** (53 rows preserved, multiset equal, single diff candidate); selection cleared; reveal shows dropped rows at title bounds `[154,106,254,138]` / `[154,217,245,249]`; playback state before `last_index=4,pos=11020` -> after `last_index=2,pos=11020`, same active `Music` queue, paused | **PASS** |
| (5) Single-row regression `c1-single-top` (v1) | no selection (single handle) | `Sub Two C`, handle `(50,282)`, pointer y=296 | 45 compact frames all y=296.0, err 0.0 px, **range 0.0 px**, 0 missing; queue DB before == after | **PASS** |

Additional notes per group:

- (1) Files: `result-c1-block-top.json`, `analysis-c1-block-top.json`, `c1-block-top.mp4`,
  `c1-block-top.capture.txt`, frames `frames-c1-block-top/`.
- (2) Files: `result-c1-block-middle.json`, `analysis-c1-block-middle.json`, `c1-block-middle.mp4`,
  proof state/screenshot, frames `frames-c1-block-middle/`. An earlier middle capture on the
  `Rock One`/`Q5 Track 21` pair (all 46 window frames y=674.0 constant, range 0.0 px; one frame
  scored 0.847 at the same y) is retained under `evidence/first-middle-q5/`.
- (3) Files: `result-c1-block-bottom.json`, `analysis-c1-block-bottom.json`,
  `c1-block-bottom.mp4`, proof state/screenshot, frames `frames-c1-block-bottom/`.
- (4) Files: `result-c1-block-drop.json`, `db-c1-block-drop-{before,after}.txt`,
  `c1-block-drop.mp4`, `c1-block-drop-autoscroll-mid.png`, `c1-block-drop-after-350ms.png`,
  `c1-block-drop-after-1.2s.png`, `state-c1-block-drop-{selected-top,pre,post,cleared}.txt`,
  `c1-block-drop-snapshot-{before,after}.txt`; `tools/analyze_drop_motion.py` on the video shows
  motion groups at drag start/compaction (i44..68) and continuous motion across the hold/autoscroll
  and post-drop reveal (i73..106, t=1.77..3.49 s; UP recorded at `t_up_s=2.72`). Earlier bounded
  attempts archived under `evidence/first-drop-empty-target/` (release in bottom padding has no row
  target), `evidence/second-drop-cancelled/` (holding ~1.35 s let autoscroll dispose the anchor
  row's layout slot, cancelling the handle gesture with selection retained), and
  `evidence/third-drop-commit-no-reveal/` (v1 APK: commit exactly once but reveal used stale
  pre-move index 0 — fixed on v2).
- (5) Files: `result-c1-single-top.json`, `analysis-c1-single-top.json`, `c1-single-top.mp4`,
  `selected-c1-single-top.json`, `db-c1-single-top-{before,after}.txt`.

Frame-error interpretation: absolute template-match center versus pointer carries a constant
title-glyph offset for uppercase-heavy titles (e.g. `QA FLAC`, `Sunrise`) while the row itself is
fixed; the defect signature is the change across the compaction window (before failure: first
frame 0.0 px then up to +54 px). All groups show a 0.0 px frame-to-frame range across every compact
frame, matching the single-row control's 0.0 px. Low-confidence frames below the 0.85 analyzer
threshold in (3) and in the archived first-middle capture remained at the identical pixel y.

## 5. Limitations / honest scope

- Anchor measurements (1)(2)(3)(5) were taken on measurement APK **v1** (`29212e18...`), which
  contains only the anchor fix. The later bounded block-drop reveal fix was added for blocked
  true-block variant (4) and measured on **v2** (`c0ab84f9...`); v2's source delta vs v1 is limited
  to `QueueDropReveal.originOrder` and the reveal effect's latest-state/bounded-order wait, not the
  drag/compaction anchor path. Per the brief's bounded cases and no-rerun instruction, top/middle/
  bottom/single were not re-run on v2; final integrated QA will retest the final APK.
- Block drag edge autoscroll was verified while the grabbed row remained composed: a bottom-edge
  hold of ~0.4 s scrolled the compact list and the drop committed/revealed; a much longer hold
  (~1.35 s, archived second attempt) let the anchor row leave LazyColumn composition, cancelling
  the drag with selection retained. That disposal limitation is pre-existing and not changed here;
  it is reported rather than hidden.
- Detector scores on lifted selected rows in middle/bottom are lower (0.84-0.88) than the top
  case (0.99) due to row/highlight rendering; matched positions were constant at 0.0 px range and
  validated against the same analyzer/checker used for the QA failure.

## 6. Final restoration, sync, graceful actual exit

- Removed own device temp dirs (`/sdcard/fixer-block-anchor-fw12e`, `/data/local/tmp/fixer-block-anchor-fw12e*`)
  after force-stopping the app (`pidof` empty; `evidence/pre-restore-app-stop.txt`,
  `evidence/cleanup-owned-device-dirs.txt`).
- Restored exact `baseline/app-data.tar` with app stopped (`tools/restore-baseline.ps1`: force-stop,
  remove `shared_prefs databases files`, extract baseline tar, remove pushed tar, guest sync).
- `tools/verify-restore.ps1` (`final-verification/VERIFY_RESULT.txt`):
  - restored raw tar and post-SQLite re-extract tar SHA256 **`7960f2e0...`** equal baseline
    (`raw_tar_equal=True`, `reextract_raw_equal=True`);
  - tree equal, device file hashes equal, extracted-file-hashes equal, re-extract hashes equal;
  - ordered rows SHA256 `619301da...` + logical dump SHA256 `a9a3c2ca...` equal baseline;
    `sqlite_integrity=integrity_check ok`;
  - settings diffs global/secure/system **NONE**; MediaStore count 58 / IDs equal; Music files
    equal; audio stream 3 = 0; app pid empty.
- Guest `adb -s emulator-5554 shell sync` exit 0 (`evidence/final-guest-sync.txt`).
- Final after-cleanup app-data tar (`evidence/final-after-cleanup-app-data.tar`) SHA256
  `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799` equals baseline
  (`evidence/final-after-cleanup-tar-hash.txt`).
- Graceful stop with own helper `mcp-emulator.ps1 stop -KillEmulator`: requested
  2026-12-21T09:00:37-08:00; emulator/qemu processes actually exited 2026-12-21T09:00:58-08:00
  (21.1 s); `adb devices` empty; `evidence/final-stop.txt`. `.orchestra/DEVICE_RELEASED` written;
  lease not reacquired.

## 7. User checks on POCO (not executed here)

1. Real-finger block drag top/middle/bottom feel: verify no visible downward bounce during the
   180 ms compaction; selected block stays under the finger (our emulator captures show 0.0 px
   movement across every compact frame, with only a constant title-template offset).
2. Long bottom-edge block autoscroll hold: reproducing the pre-existing cancellation after the
   grabbed row scrolls out of composition (selection remains). A shorter hold + release on a row
   commits once and reveals the dropped block.
3. Block drag in shuffled active queue and shown non-active saved queue visual feel (block drag is
   active-queue only; shown non-active selection/tap behavior untouched and not re-run per brief).
4. Visual reveal animation after long block drop (scroll to dropped block) and single-row drop
   reveal feel on hardware.
