# QA_REPORT — queue-order-switch-fw12d

Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\queue-order-switch-fw12d`
Device: sole `ssilencce-mcp` emulator (AVD `ssilencce-mcp`, default GPU, `-no-audio`), silent rules.
Evidence root: `runtime/verify/results/run12-fw12d/queue-order-switch/` (`evidence/`, `tools/`).

## Scope

Queue order switch race (A -> B active switch, selector/browsed queue + Resume, library/chain
switches, shuffle off/on, randomize play-all, in-place special shuffle, Replace/Merge). All device
work used the existing populated baseline fixtures; no new media fixtures were created, no
download was performed, the two forbidden YouTube ids were never used, and
`C:/Users/geode/Documents/Música` was never written.

## Data preservation (hard gate)

Before any device mutation, with the app force-stopped:

- Baseline app-data tar: `baseline-app-data.tar`, size 1,212,928 B, SHA256
  `2cbaf0ab93425476dfe626e3d47423bbacc0f8c76fdf127fac76afad1a2ff178`.
- Counts (`baseline-table-counts.txt`): HistoryEntity 56, NamedQueueEntity 11,
  NamedQueueItemEntity 129, PlayCountEntity 52, PlayEventEntity 220, PlaylistEntity 2,
  SongEntity 4, QueueEntity 3, all other tables 0; MediaStore audio rows 58; prefs 14,729 B,
  204 keys, `setup_wizard_completed=true`, `active_named_queue_id=d33148b5-...`.
- Raw DB/WAL/SHM captured before any device SQLite read (`baseline-db-raw/`); logical ordered-rows
  SHA256 `e018b93519fe1102ea396d79af6b476ccf0d7611632de51283c79101cd9c5a31`; canonical logical
  dump `e291f8d501a259e9f1c69754e9c59aa0741a9c290eac5b13da228504d61f1ebc`; prefs SHA256
  `04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182`.
- Settings/network/display lists saved (`baseline-settings-{global,secure,system}.txt`).

After measurements, restored the exact full captured tar while force-stopped
(`restore-baseline.ps1`, `restore-baseline-summary.txt`):

- Restored raw tar SHA256 **equals** `2cbaf0ab...` (size 1,212,928 B); normalized tree 35/35 lines
  match; 29/29 raw file hashes match; logical ordered rows SHA256 match `e018b935...`; canonical
  logical dump match `e291f8d5...`; prefs SHA256 match `04cabf5b...`; all 18 table counts match;
  MediaStore 58 rows; settings diffs only `Phenotype_boot_count` (108 -> 110) in global, none in
  secure/system.
- Guest `sync` exit=0; app `pidof` empty; final raw re-capture tar SHA exact match; graceful
  helper `-KillEmulator` stop; all emulator/qemu processes exited=True remaining=0; `adb devices`
  empty; audio stream 3 volume 0 muted true before stop.
- `.orchestra/DEVICE_RELEASED` written for the next worker.

## Builds / compile verification

- Pre-fix measurement DebugApk built through the shared gate
  (`:app:assembleGithubDebug`, x86_64 hash `2e8a1f8a...` at first measurement; fixed APK hash in
  `evidence/fixed-apk-sha256.txt`), installed with `adb install -r` only (no uninstall/clear/wipe).
- Final source (debug-only `QSWTRACE` instrumentation removed) formatted with `scripts/ktlint.ps1`
  for all touched Kotlin files and compiled green through the shared two-slot gate with
  `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin` (BUILD SUCCESSFUL, log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\queue-order-switch-fw12d.log`).

## Before-fix measurements (emulator traces, silent)

All queue-switch trace lines were temporary `Log.d("QSWTRACE", ...)` instrumentation removed
before final source; logs captured with `adb logcat -d -v time -s QSWTRACE` and UI state via
own `mcp.ps1` wrapper.

| Scenario | Evidence | Observed order sequence |
|---|---|---|
| Browsed `All songs` (53) -> Resume, shuffle off | `trace-03-resume-allsongs.txt` | Browsed stored order `334,345,335,346,...` shown; on Resume pref active flipped at 11.813; `ui display viewingActive=true active=All songs ids=138,348,337 total=3` (departed queue rows) at 12.074; final All songs order published 12.309, UI 12.685. Old 3-row queue shown ~0.61 s. |
| Browsed `Music` (53) -> Resume while active `All songs` had shuffle on | `trace-04-resume-music-from-shuffle.txt` | Browsed Music order `438,437,436,...`; Resume pref flip 36.036; UI at 36.507 showed departed shuffled `All songs` order `138,409,367,336,...` under Music header; final Music unshuffled published 36.679, UI 37.068 (~0.56 s stale). |
| Active `Sub Two` (3) -> `Beta Album` (2) chain switch | `trace-01-browsed-music.txt` | Pref changed 26.802; `ui display active=Beta Album ids=138,348,337 total=3` at 27.054; final `336,337` UI 27.495. |
| Browsed `All songs` with saved shuffle=true -> Resume | `trace-05-resume-allsongs-shuffle-target.txt` | Browsed stored order `334,345,...`; Resume pref flip 25.358; UI at 25.936 showed departed shuffled Music order `138,438,411,334,...`; final shuffled All songs `334,433,431,...` UI 26.817 (~0.88 s stale). |
| Library `Play all` on Albums with Randomize (active `All songs`) | `trace-06-playall-randomize.txt` | `vm setShuffleModeState Randomize` + `svc SET_SHUFFLE_STATE Randomize current=Shuffle`; final published timeline order `334,335,345,... pos=12`; confirms two-step Shuffle -> Randomize shuffle transition at acceptance. |
| Browsed `All songs` then chain Next to `Rock` | `trace-after-03` context / `ui-28` | After browsed All songs was activated, `viewedQueueId` stayed All songs; chain Next to Rock showed `viewingActive=false viewed=All songs active=Rock` with browsed All songs rows instead of active Rock. |

## After-fix measurements (fixed measurement DebugApk, silent)

| Scenario | Evidence | Observed order sequence |
|---|---|---|
| Browsed `Alpha Album` (unshuffled, 2 rows) -> Resume while active `Sub Two` | `trace-after-01-resume-alpha-unshuffled.txt` | Pref flipped with `pending=true`; UI bridge shows `viewingActive=true active=Alpha Album bound=Sub Two pending=true bridge=true ids=334,335 total=2` (browsed rows, no departed `138,348,337`); final publish `ids=334,335` with bound updated; no order change or departed-row flash. |
| Browsed `All songs` (shuffled target, 53 rows) -> Resume | `trace-after-02-resume-allsongs-shuffled.txt` | Pref flip 28.934 `pending=true`; UI 29.254 `loading=true ids= total=0` (no departed rows, no stored preview reorder); intermediate pass discarded (`orderInputsChanged=true`); only final shuffled order `334,348,383,20,... pos=29` published 29.536; UI 30.011 shows same final order with `loading=false` bound=All songs. |
| Direct active switch `Rock` -> `Music` (saved shuffle=true) via manager chain Next | `trace-after-04-chain-next-direct.txt` | Pref flip 40.524 `pending=true` bound=Rock; UI 40.833 `loading=true ids= total=0` (no departed Rock rows); intermediate pass discarded; final shuffled Music order `438,383,359,21,... pos=18` published 41.130 with bound updated; UI 41.629 final order, no intermediate order rendered. |

## Limitations / honest notes

- Replace vs Merge toggling and in-place special shuffle were not separately re-measured after
  the baseline restore within the device lease window; both paths share the fixed stale-publish
  filter, and in-place special shuffle is covered by the combined `MOVE_QUEUE_BLOCK` +
  `EXTRA_SHUFFLE_STATE=Off` change (`PlaybackService.kt` / `PlayerViewModel.kt`).
- Randomize play-all was traced before the fix only (trace above); the after-fix stale-pass gate
  applies to its timeline/shuffle emissions.
- UI interaction/playback was verified via accessibility state, logs and dumpsys; no sound was
  produced (AVD `-no-audio`, stream 3 muted/0, PC audio untouched).
