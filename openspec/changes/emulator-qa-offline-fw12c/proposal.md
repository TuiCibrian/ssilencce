# emulator-qa-offline-fw12c — RUN12 fw12c focused offline/retry retest (QA-only)

## Why

Focused QA retest after `fixer-offline-fw12c` (same-process download retry/backoff wake,
offline/constraint wait state and UI, Retry/Cancel fairness) on the refreshed integration DebugApk
(Tree `85e34c041169c1f17e57edafebc98113ee649d82`) after renewed source gate/review PASS. A prior
player QA cleanup gap (derived `files/datastore/appWidgetLayout-2/-3` cache bytes) had to be
repaired from the documented complete preceding baseline before any retest mutation.

## What Changes

- QA-only, no source fixes. Fresh silent `ssilencce-mcp` session with own `tools/mcp-emulator.ps1`
  (default GPU, `-no-audio`, `-no-snapshot`, `-no-boot-anim`), stream 3 volume 0 + adj-mute before
  launches/playback and at cleanup; single reused MCP session.
- Mandatory first action: inspected current device data against the player baseline captures and
  the preceding complete downloads baseline tar; restored the two derived layout cache files from
  that tar (`appWidgetLayout-2` 250 B `0467a490…`, `appWidgetLayout-3` 260 B `e21490fd…`) and
  preserved all six captured primary player baseline files byte-for-byte; captured own complete
  stopped-app baseline tar/hashes/network state before installing the refreshed manifest DebugApk
  (installed with data preserved, `adb install -r`).
- Case 1 (two sub-checks): (a) offline enqueue of safe `dQw4w9WgXcQ` with Wi-Fi-only off, network
  disabled, app open in the same process: truthful `Waiting for network` wait UI with no artificial
  attempts/progress for a bounded 30 s; (b) real safe extraction failures with usable transport
  (app-UID-only IPv4+IPv6 firewall rejection while system connectivity stayed online), followed by
  live 10 s / 20 s retry-backoff wakes, further attempts and terminal `Failed` in the SAME process
  without force-stop/relaunch.
- Case 2: Retry from `Failed` while offline → `Waiting for network`; Cancel during that wait before
  connectivity was restored; remove blocks + restore network; verify `Cancelled` persists, no
  output file, and a cold relaunch keeps `Cancelled` with no active progress.
- Exact restoration of the captured complete app-data baseline (tree + key hashes), network/proxy
  settings and firewall rule-lines; own temp fixtures removed; emulator stopped with
  `-KillEmulator`; evidence under `runtime/verify/results/run12-fw12c/offline-retest/` and reports
  under `openspec/changes/emulator-qa-offline-fw12c/`.
- Never enqueued or downloaded protected ids `___5em4BNjg` / `H5eOMgssfbU`; only safe unrelated
  `dQw4w9WgXcQ` was used. No download was completed (incident disclosure in QA_REPORT.md).
