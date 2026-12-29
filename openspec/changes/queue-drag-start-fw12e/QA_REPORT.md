# QA_REPORT — queue-drag-start-fw12e

## Device lease / state

- Lease: sole silent `ssilencce-mcp` measurement-only lease used in this continuation; no physical device, main repo, user Music, PC audio or banned IDs touched.
- Silent rules: AVD `ssilencce-mcp`, default GPU, `-no-audio`, stream 3 volume 0 + mute before/after launches.
- Fixed measurement APK (built earlier at 14:32, unchanged): sha256
  `d28df328e3c7b7364e600060c2985ca4846e509a31a2bb4f3e3bcea364f57e81`, size 71,525,195.
- Leftover own measurement automation (`run_after_cases.py`) was stopped before device interaction; qemu/shared server/other agents were not touched.
- Final state: exact original baseline restored and verified, emulator stopped gracefully, `.orchestra/DEVICE_RELEASED` written at 15:09:29-08:00 (see Restoration proof below).

## Registered device measurement (1 case): single-row pickup, BEFORE/AFTER numeric frame proof

Case: `nonactive-top` — Music queue shown non-active ("Not playing", 53 songs; active queue Sub Two) scrolled to top; single-row handle pickup on first row `Sub Two C`;
handle center `(50, 282)`, pointer moved to `(50, 296)` (`move_dy=14`) and held 900 ms then CANCEL; screenrecord 540x1200 12 Mbps.

- BEFORE retained evidence (play-list APK, recorded earlier): `evidence/before-nonactive-top.mp4`
  (199 extracted frames), `analysis-before-nonactive-top.json`.
  - Picked title `Sub Two C` template correlation >= 0.998, compact x center 123.
  - Compact frames (analysis i=45..88, t=1.264..2.565 s): title y center **247.0 px** vs pointer y 296
    → **error -49.0 px constant**, max abs error 49.0 px.
- AFTER evidence (own fixed measurement APK): `evidence/after-nonactive-top.mp4`
  (195 extracted frames, valid capture), `evidence/analysis-after-nonactive-top.json`,
  `evidence/pickup-proof-summary.json`, state files `state-after-music-shown-top*.txt`.
  - First compact frame: analysis i=38 (t=1.218 s), picked title y center **310.0 px** at x center 123,
    template correlation 0.998 → **+14.0 px below pointer y 296** (BEFORE: -49 px).
  - Analysis i=38..56 (19 frames, t=1.218..1.541 s): picked title stayed at y=310.0, error **+14.0 px**.
  - Analysis i=57..84 (28 frames, t=1.566..2.099 s, through the 900 ms hold until cancel): the picked
    `Sub Two C` title is **no longer rendered/detected**; best template correlation drops to <=0.94 and
    matches the neighbouring row `Sub Two B` (y=355→291→285→282). The completed compact list starts
    at `Sub Two B` (title y=282) with no `Sub Two C` row visible.
  - After CANCEL (i>=85): `Sub Two C` returns as a full row (y≈252, correlation 0.997).
- **Outcome label: APP FAIL** (separate fixer required; not PASS).
  - The picked compact row does not stay centered under the finger even on the first compact frame
    (+14 px error) and then disappears entirely during the hold/compaction (`Sub Two C` absent from
    rendered frames while the drag is still active). Likely interaction of compact-row `clipToBounds`
    during transition with the inner `graphicsLayer` `translationY` compensation moving content out of
    the clipped 28 dp row; needs a separate source fixer.
  - Retained BEFORE/AFTER frame sets and timing JSON are under `runtime/verify/results/run12-fw12e/queue-drag-start/evidence/`.

## Required modes/variants NOT executed (honest pending list for final queue QA / known POCO injection checks)

The earlier retained BEFORE recordings cover 8 cases, but AFTER measurement was limited to the single case above (per small-scope continuation). Not executed/not verified on the fixed APK:

- single-row pickup AFTER at active queue top / middle / bottom;
- single-row pickup AFTER at shown non-active queue middle / bottom;
- long-press single-row pickup AFTER (stationary 700 ms hold then drag);
- multi-select block drag AFTER (active queue, selected rows, shared graphicsLayer compensation, frozen fallback);
- compact 28 dp row layout / surrounding rows compacting around the finger without list jump;
- edge autoscroll / bottom-edge hold acceleration AFTER, anchor leaving composition fallback;
- commit-once drop, fresh drop resolution with live pointer, single-row drop coordinate compensation,
  zero-movement release guard;
- 220 ms drop reveal and drop-reveal-to-dropped-row behavior;
- top-of-list clamp behavior (absolute start cannot scroll backward);
- cancel / queue-switch / selection-clear anchor-state reset;
- final queue QA on POCO injection path (ADR-082 active vs shown non-active rules).
These remain pending final queue QA and must not be claimed as PASS.

## Off-device analysis (source/frame reasoning, earlier work)

Root causes and exact changes are documented in `DOCS_DELTA.md`:

1. fw12c compaction shrank all rows to 28 dp at drag start; rows above the picked row shrank
   upward and moved its slot/list content by the total shrink above it.
2. Single-row reorderable pinned the pre-compaction top while the compact content/grip reflowed
   to 14 dp from the top (16-24 dp drift from the grab point).
3. Block drag had no layout compensation and stale `sourceCenterY` pointer tracking/target
   refresh; single/block drop resolution used raw finger coordinates against compacted slots.

Fix summary (intended; measured AFTER fails as above):

- Animated anchor scroll (`listState.animateScrollBy(-shift, tween(180, FastOutSlowInEasing))`)
  at drag start for single-row and block drags, cancelled on preview swap/stop/cancel/queue
  switch; rows above the anchor pivot around the picked row.
- Finger-centered compact row compensation from the first compact frame: single-row inner
  `graphicsLayer` (`grabOffset - 14 dp`), block shared dynamic `graphicsLayer`
  (`delta + grabExtra + (initialAnchorTop - currentAnchorTop)`, frozen fallback +
  edge-scroll offset when the anchor leaves composition).
- Live pointer tracking on every pressed pointer event; block drop target refreshed from
  `snapshotFlow { listState.layoutInfo }` and resolved freshly at release; zero-movement release
  is a no-op; single-row release pointer mapped by `-dragGrabCompensationPx` before
  `resolveQueueDropIndex`.

## Build / compile verification (earlier off-device work; no rebuild in continuation)

- Format: `scripts/ktlint.ps1 format app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt app/src/main/java/com/ssilencce/ui/screen/queue/QueueReorderDrag.kt` — passed.
- Shared two-slot gate attempts/infrastructure retries (combined tasks arg error; OOM on fdroid/playstore;
  external daemon stop retries) ended green per flavor earlier: `:app:compileFdroidDebugKotlin` green
  (1m 41s), `:app:compilePlaystoreDebugKotlin` green (1m 39s), and final combined
  `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin :app:compilePlaystoreDebugKotlin`
  **BUILD SUCCESSFUL in 4s, exit 0** (69 tasks up-to-date). `./gradlew --stop` executed after the final
  gate earlier.
- Own fixed measurement build: `:app:assembleGithubDebug` succeeded earlier (14:32, 1m 7s, sha256 above).
- No source changes, audit or builds were performed in this measurement-finish continuation.

## Restoration / exact baseline proof (PASS)

- Original pre-mutation baseline archive retained untouched:
  `runtime/verify/results/run12-fw12e/queue-drag-start/baseline/app-data.tar`
  sha256 `c1ff36feff90ef260ee435a1bcc4c431422048039a4d438610e3be129a375787` (matches `.sha256`; not recaptured).
- Restored exact archive via `restore-baseline.ps1`; removed only own device fixtures:
  `/sdcard/drag12e_cap.mp4`, `/sdcard/testcap.mp4`, `/data/local/tmp/now-hashes.txt`,
  `/data/local/tmp/pf-restore.tar`, `cache/drag12e-baseline`, `cache/drag12e-verify`.
- App force-stopped (no pid), guest `sync` executed.
- Settings: `settings-global`, `settings-secure`, `settings-system` equal baseline exactly
  (`Phenotype_boot_count` restored to 119); stream 3 volume 0 + mute.
- SQLite verification on device cache copy (originals untouched): `pragma integrity_check` = `ok`;
  logical dump sha256 `85a97713610d4db348d97a50027452c4b6b359c54adfacad4114ad8f802221f0` = baseline.
- Post-restore full checks (`final-verification/`): device tree 35 lines = baseline; device file hashes
  29 files = baseline; extracted raw files (29) = baseline hashes; ordered-rows sha256
  `c9d0245e1d4fe7ebdb6133c4a2d97d761710b403b0121624106637bea4a7268c` and bytes = baseline; table-counts = baseline;
  raw DB re-extracted after SQLite checks = baseline raw-db hashes (db `0f9bb0f6…`, wal `5c1cba63…`, shm `9a631bf6…`).
- Emulator stopped via `scripts/mcp-emulator.ps1 stop -KillEmulator` at 15:09:08; qemu/emulator exited at
  15:09:29 (20.9 s); adb devices empty; no manual qemu kill. `.orchestra/DEVICE_RELEASED` written after exit.

## Focused self-review (vs `.orchestra/PATCH_BASE`, earlier source pass)

- Source diff unchanged in this continuation: only
  `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt`,
  `app/src/main/java/com/ssilencce/ui/screen/queue/QueueReorderDrag.kt` plus
  `openspec/changes/queue-drag-start-fw12e/*`; evidence under `runtime/verify/results/run12-fw12e/`.
- No docs/main-repo/version/test/contributor/history edits; no debug logging. FAIL item above is for a separate fixer.
