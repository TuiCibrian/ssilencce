# tasks — emulator-qa-offline-fw12c

- [x] Read AGENT_PROTOCOL/BRIEF and fixer-offline-fw12c DOCS_DELTA; verify refreshed manifest DebugApk hash/gate/review
- [x] Start fresh silent ssilencce-mcp via own `tools/mcp-emulator.ps1`; mute stream 3 (volume 0 + adj-mute); keep app force-stopped
- [x] Inspect/reconcile downloads complete baseline tar vs player baseline captures vs current restored device data (`reconcile-proof.txt`)
- [x] Recover `appWidgetLayout-2/-3` from downloads baseline tar originals and verify size/hash; preserve 6 captured primary player baseline files byte-for-byte (`repair-restore-log.txt`, `repair-device-hashes.txt`)
- [x] Capture own complete stopped-app baseline tar + per-file hashes/listing + DB dump/counts + network/settings/audio/external state (`baseline-*`)
- [x] Install refreshed manifest DebugApk with data preserved (`adb install -r`), verify device `base.apk` SHA256 matches manifest
- [x] Case 1a: offline/constraint wait (`Wi-Fi only` off, Wi-Fi+mobile data off, safe `dQw4w9WgXcQ`) → truthful `Waiting for network` UI, no stale Downloading/progress, attempts=0 for 30 s, same process (`case1-05/06/07-*`, timeline)
- [x] Case 1b: safe real extraction failures with usable transport (dual-stack app-UID firewall rejection), live 10 s/20 s backoff expires, attempts 1→2→3 and terminal `Failed` with reason/Copy details/Retry in the SAME process without force-stop/relaunch (`case1b2-*`); disclose IPv4-only first-attempt incident and reset
- [x] Case 2: Retry from Failed while offline → Waiting for network; Cancel during wait before reconnect; app blocks removed and network restored; Cancelled persists, no output; cold relaunch preserves Cancelled, no active progress/output (`case2-*`)
- [x] Remove own temp fixtures (`cache/downloads`); restore complete baseline app data tar + verify tree/hash/file-set equality, network settings and firewall rule-lines (`postqa-*`)
- [x] Unroot adbd to shell, final mute, stop emulator with `-KillEmulator`; verify no device/process remains (`post-stop-*`)
- [x] Write proposal/tasks/DOCS_DELTA/QA_REPORT/STATUS (DONE)
