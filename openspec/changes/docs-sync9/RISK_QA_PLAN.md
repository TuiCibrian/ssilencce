# Run 9 risk QA plan — docs-risk9

Status: **planning complete**. This worker did not start an emulator/device, install an APK or
capture runtime evidence. The five files under `risk-qa/` are the remaining QA assignments.

## Authority and supersession

Director/user **decision A (2026-12-04)** replaces the exhaustive 26-chunk plan:

- **Retained:** `chunk-01` **PASS** (the R9-01-1 launch blocker is closed) and the result of the
  `qa9-c02` chunk that was already running when decision A landed. Let that session finish. Do
  not rewrite its evidence or `QA_STATE.md`; its notes remain valid history.
- **Cancelled:** old `qa/chunk-03.md` … `chunk-26.md` are **NOT to be run**. Their files stay as
  history only. Do not use the old chunk index to dispatch new work.
- **Authoritative remaining QA:** this `RISK_QA_PLAN.md` and
  `risk-qa/chunk-01.md` … `risk-qa/chunk-05.md`.

The old `QA_PLAN.md` carries a supersession note at the top. This plan adds no emulator cases
beyond the five below.

## The five bounded risk chunks

| File | Area | Cases |
|---|---|---|
| `risk-qa/chunk-01.md` | Queues and playback | 5 |
| `risk-qa/chunk-02.md` | Named-queue backup/restore | 3 |
| `risk-qa/chunk-03.md` | Folder/library play-all | 4 |
| `risk-qa/chunk-04.md` | Lyrics A-B and translation | 3 |
| `risk-qa/chunk-05.md` | Search Back/IME | 5 |

Every chunk is a **fresh opencode session**, runs only its own cases, and has at most five focused
cases. Do not combine two chunks into one session.

## Mandatory environment (repeated in every assignment)

- Target **only** the `ssilencce-mcp` AVD. Never start or touch another AVD. The physical POCO
  is **not** a QA target; never run device commands against it.
- Start/stop only through the isolated run-9 launcher, **invocation only**:
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1 start`
  / `stop -KillEmulator`. Never edit either launcher copy.
- The launcher must use `-no-audio` with the **default GPU** and no `-no-window`,
  swiftshader or angle. If a launch does not do that, stop and report; do not change the script.
- One QA session owns the AVD at a time. Before `risk-01`, confirm `qa9-c02` has ended/closed and
  no other QA session holds the device. If the AVD is still in use, stop and report instead of
  sharing it. Reuse an already-running `ssilencce-mcp` after the identity check; do not restart it
  unnecessarily.
- Before playback and after **every** app/emulator relaunch or reboot, on the target serial only:
  `adb shell cmd audio set-volume 3 0` and `adb shell cmd audio adj-mute 3`.
  Verify `STREAM_MUSIC` is muted with volume `0` in `dumpsys audio`. Verify playback only through
  `dumpsys media_session`/UI; never listen.
- **Never change PC audio** (no host mute/unmute/volume scripts) and never use a physical device.
- QA is evidence-only: no app/source/config/test/version edits, no Gradle builds and no history
  changes. Temporary probes (scripts, LRC/TTML fixtures, ZIP rewrites, translator probes) live only
  under the runtime evidence folder. Do not add test configurations.
- If the same interaction fails three times, stop and report with the exact commands/state; do
  not loop or keep retrying.

The adb binary is:
`C:\Users\geode\AppData\Local\Android\Sdk\platform-tools\adb.exe`.

## Evidence and findings

Evidence root for every chunk:
`C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\runtime\verify\results\run9\risk-01`
… `risk-05` (one folder per chunk, exactly `risk-01` … `risk-05`).

Each session writes `notes.md` with:

- build/commit and APK path/SHA-256/package/version, AVD name and serial;
- launcher hash and the identity/mute command outputs at start, after every relaunch, and at end;
- a case table with **PASS/FAIL**, evidence filenames and interaction-attempt count;
- for failures, steps, expected vs actual, a logcat excerpt and a screenshot/UI dump.

Stable finding IDs are `R9-R<chunk>-<case>` (for example `R9-R1-2`). They never change across
retests. PNGs stay local and out of patches. Do not edit `QA_STATE.md`; the coordinator owns it.

A case is PASS only when its expected observable state is reached without a crash/ANR and the
evidence is saved. A screenshot-only "looks fine" is not a behavioral PASS. A FAIL is fixed by a
fixer, the coordinator re-runs the compile gate, and a fresh session retests **only the failed
item**. Do not start the next risk chunk while a finding is open.

## Scope boundaries

In scope: behavior/state only for queues and playback, named-queue backup/restore, folder/library
play-all, lyrics A-B and translation, and search Back/IME.

Out of scope (deferred to `USER_CHECKS_ON_POCO.md`): centring, circles/badges/icons, lyrics-sheet
look/highlight, blur/accent, modal/sheet styling, profile/layout, general list-bottom/touch-target
look, edits/share-card PNG/MP4/GIF/Story quality/dimensions, artwork/widgets/notifications.

This plan does not claim that every screen from the old 26-chunk plan was exercised, and it adds
no new emulator cases.

## Emulator shutdown

The AVD stays running and silent through the risk chunks. Stop it only after the final risk chunk
(`risk-05`) passes. If `risk-05` has a finding, leave it running for the failed-only retest unless
the coordinator directs otherwise. An earlier chunk never stops it.
