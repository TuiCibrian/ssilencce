# PROGRESS — fixer-block-anchor-fw12e

- **2026-12-21T08:00–08:02-08:00** — Read protocol/brief, `qa-queue-fw12e` report/json and
  `analysis-c1-block2-top.json` + selected/pre state. Confirmed genuine +54 px block bounce after
  an anchored first compact frame; root cause traced to `Modifier.animateItem` placement lag
  double-compensating the selected block's anchor `graphicsLayer` during compaction.
- **2026-12-21T08:02–08:04-08:00** — Created openspec `proposal.md`/`tasks.md`; implemented the
  minimal fix in `QueueScreen.kt` (skip `animateItem` on `blockDraggingThisRow` while block drag
  is active). ktlint format/check exit 0. Code delta vs seeded tree: +4/-1 lines, one file.
- **2026-12-21T08:04–08:08-08:00** — Shared one-slot gates: combined 3-flavor compile gate ran
  github+fdroid green and playstore OOM; retry gate `:app:compilePlaystoreDebugKotlin` BUILD
  SUCCESSFUL; final combined gate (3 compiles + `:app:assembleGithubDebug`) BUILD SUCCESSFUL exit 0
  (gate handled daemon stop). Own x86_64 debug measurement APK:
  sha256 `29212e1847b215bf8af1757ada947807c2bda0615fe1a3410333ff47b9d9ac3d`
  (71,791,831 B).
- **2026-12-21T08:05-08:00** — Emulator start (own serial-targeted helper copy; AVD
  `ssilencce-mcp`, `-no-snapshot -no-boot-anim -no-audio`, default GPU); identity verified; stream 3
  volume 0 + mute. Complete populated baseline captured before any mutation: raw tar 1,362,944 B
  sha256 `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799`, ordered rows
  `619301da9f0261f4b58dc3a02b36680e73d2d6b46c083a73a7ff65aca25ee7d5`, logical dump
  `a9a3c2ca4e4458bff0bc91aff726cef6032176d90465a4cbcc9f1a370d8d764e`, 11 named queues/129 items/
  2 playlists/56 history/52 playcounts/220 events/58 MediaStore audio/setup complete.
- **2026-12-21T08:09–08:10-08:00** — Installed own measurement APK with `install -r`; device
  `base.apk` sha256 equals measurement APK. Launched app muted.
- **2026-12-21T08:10-08:00** — Measurement (1) true-block top `c1-block-top`: positively verified
  `2 selected` (`Sub Two C` + `Sub Two B`), anchor handle `(50,482)`, pointer y=496; first compact
  frame err +0.5 px, all 43 compact frames err 0.5 px, 0 missing frames -> PASS (was +54 px bounce
  before fix). Selection cleared afterwards.
- **2026-12-21T08:11-08:00** — First bounded attempt at measurement (2) true-block middle:
  long-press on `Rock One` did not reach `1 selected`; no capture taken, not counted. Diagnosing
  selection injection before retry (will positively verify 2 selected before any capture).
- **2026-12-21T08:12–08:35-08:00** — Diagnosed selection verification and cleaned stale selection:
  the selection bar (`N selected`/`Cancel`) is a LazyColumn item at the very top of the queue, so
  while scrolled to the middle/bottom it is not composed and its text is absent from the UI tree;
  earlier "failed" long-presses had actually toggled off-screen selection. Updated own harness to
  scroll to the top and positively verify the visible `2 selected` bar after selecting every pair
  (and to clear only at the top). No app selection semantics changed.
- **2026-12-21T08:35–08:40-08:00** — Measurement (2) true-block middle `c1-block-middle`:
  positively verified `2 selected` at top (`QA M4A` + `QA FLAC`), scrolled back, anchor handle
  `(50,764)` pointer y=778; first compact frame y=775.0; all 46 compact-window frames y=775.0
  (frame range 0.0 px; static -3.0 px is the all-caps glyph-template center offset vs pointer);
  0 missing frames at analyzer threshold -> anchor stable through compaction (was +54 px bounce).
  Earlier distinct-title attempt (`Q5 Track 21`, `QA M4A` pair) archived under
  `evidence/first-middle-q5/`: 46 window frames all y=674.0 constant, range 0.0 px. Selection
  cleared at top.
- **2026-12-21T08:40–08:41-08:00** — Measurement (3) true-block bottom `c1-block-bottom`:
  positively verified `2 selected` at top (`Sunset` + `Sunrise`), anchor handle `(50,726)`,
  pointer y=740; full 45-frame compact window all y=736.0 (range 0.0 px); 44 frames >=0.85
  analyzer confidence, one frame i=52 scored 0.844 at the same y=736.0 (detector confidence dip,
  no motion/missing row; 3 frames <0.86 all same y). Selection cleared at top.
- **2026-12-21T08:42-08:00** — Measurement (5) single-row regression control `c1-single-top`:
  active Music top `Sub Two C` handle drag, pointer y=296; first compact y=296.0, all 45 compact
  frames y=296.0 / err 0.0 px, 0 missing, selection absent, queue DB unchanged -> PASS.
- **2026-12-21T08:43–08:47-08:00** — Measurement (4) block drop/autoscroll first attempts
  archived (`first-drop-empty-target/`, `second-drop-cancelled/`): holding in bottom padding has
  no row target; holding too long lets the autoscrolled anchor row leave composition so the
  gesture cancels. Short bottom-edge hold + release on a rendered compact row committed exactly
  once: after = before with block `[438,437]` (`Sub Two C`,`Sub Two B`) moved from 0 to 17, 53
  rows preserved, selection cleared; autoscroll captured in mid-hold screenshot/video. Reveal
  check failed: post-drop viewport stayed at new row 0, not the dropped block at 17. Root cause:
  the reveal `LaunchedEffect(dropRevealRequest)` captured the pre-move `displayQueue` and
  `queueContentOffset` (block drags have no `previewQueue`), so at +220 ms it resolved the anchor's
  old index 0 and scrolled to item 1 instead of waiting for the asynchronously published order.
- **2026-12-21T08:48–08:53-08:00** — Added minimal bounded reveal fix in queue drag code:
  `QueueDropReveal` carries the pre-drop displayed key order for block drops; the reveal effect
  uses `rememberUpdatedState` for preview/display order, content offset and bottom inset, and waits
  up to 1200 ms for the displayed order to leave that snapshot before resolving the dropped key's
  index. Shared one-slot rebuild gate started; next: install rebuilt measurement APK, re-measure
  block drop/reveal/autoscroll, then exact baseline restore/verify/sync/graceful stop/report.
- **2026-12-21T08:54–08:56-08:00** — First rebuild gate failed compile from a duplicate
  `latestDisplayQueue` local name; renamed reveal state holders to unique names, ktlint format/check
  exit 0; shared one-slot gate (all 3 flavor compiles + `:app:assembleGithubDebug`) BUILD
  SUCCESSFUL exit 0. Rebuilt x86_64 APK sha256
  `c0ab84f9a74d3fb755fb6a0d002bf07a64b59b75ca4c52e1bb7862039528d74c` (72,489,158 B); installed
  `-r`; device base.apk hash matched. Previous anchor-only measurement APK kept as
  `apk/measurement-x86_64-v1-anchor-only.apk` (sha256 `29212e18...`).
- **2026-12-21T08:56–08:59-08:00** — Measurement (4) on v2 APK, `c1-block-drop`: positively
  verified `2 selected` at top (`Sub Two A` + `Rock Two`, remaining Music queue after earlier
  bounded drop attempts); block drag compacted; bottom-edge hold autoscrolled while drag active;
  released on a rendered compact row. Result PASS: after = before with block `[436,431]`
  (`Sub Two A`,`Rock Two`) moved from 0 to 16 exactly once (53 rows preserved), selection cleared,
  reveal brought dropped rows back on screen at title bounds `[154,106,254,138]` /
  `[154,217,245,249]`; video motion groups confirm hold autoscroll + reveal scroll; all audio-mute
  checks held. Earlier attempts archived under `evidence/first-drop-empty-target/`,
  `second-drop-cancelled/`, `third-drop-commit-no-reveal/`.
- **2026-12-21T09:00-08:00** — All bounded measurement groups complete (top/middle/bottom/single
  on v1 APK = anchor-fix-only; drop/reveal on v2 APK = anchor fix + bounded block-drop reveal wait).
  No rerun of top/matrix/activation/persistence. Proceeding to force-stop, clean owned device
  temp dirs, exact baseline restore + verification, sync, graceful actual-exit stop, reports.
- **2026-12-21T09:00–09:01-08:00** — Restore/verify/stop complete: app force-stopped (pid empty),
  own `/sdcard` + `/data/local/tmp` paths removed; exact baseline tar restored; `verify-restore.ps1`
  reported raw tar/re-extract hash `7960f2e0...` equal, tree/file/extracted/reextract hashes equal,
  ordered rows `619301da...` + logical dump `a9a3c2ca...` equal, sqlite_integrity ok, settings
  global/secure/system diffs NONE, MediaStore 58 IDs equal, Music files equal, audio stream 3 = 0,
  app pid empty; guest sync exit 0; final-after-cleanup tar equals baseline; own helper stop
  requested 09:00:37 and actual emulator/qemu exit detected 09:00:58 (21.1 s), adb devices empty;
  `.orchestra/DEVICE_RELEASED` written.
- **2026-12-21T09:01-08:00** — Final focused self-review vs seeded tree: only `QueueScreen.kt`
  (+33/-8) and `QueueReorderDrag.kt` (+6) source delta plus new `openspec/changes/fixer-block-anchor-fw12e/`
  docs; no debug code, version/test/string/preference/schema/maintained-doc edits. Wrote
  `DOCS_DELTA.md`, `QA_REPORT.md`, updated `proposal.md`/`tasks.md`/`PROGRESS.md`, STATUS DONE.
