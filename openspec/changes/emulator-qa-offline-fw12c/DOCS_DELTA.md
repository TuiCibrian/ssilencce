# DOCS_DELTA — emulator-qa-offline-fw12c

QA-only chunk: no source changes, no doc updates required. Full report:
`openspec/changes/emulator-qa-offline-fw12c/QA_REPORT.md`. Raw evidence (not exported):
`runtime/verify/results/run12-fw12c/offline-retest/`.

## Decisions / notes

- **Mandatory player-QA cleanup gap repair (done first).** Provenance: the downloads baseline tar
  (`…/emulator-qa-downloads-fw12c/runtime/verify/results/run12-fw12c/downloads/evidence/baseline-app-data.tar`,
  1,176,064 B, sha256 `43b89b5c62775f7cf8674fb4ced091aeb0150383b056931726bc29b62911d1ab`) was restored
  and verified with `final full app-data tree match=True` on device at 17:42:34; its post-restore
  device tar (`postqa-final-device-app-data.tar`) has the identical sha256. From it I restored the
  two ordered derived layout files: `files/datastore/appWidgetLayout-2` 250 B sha256
  `0467a4906d31cd06257165356f152c80cdc6580f46a097e28643f406d333b1bf` and `appWidgetLayout-3` 260 B
  sha256 `e21490fdb872228650f5f3cfe1439993d2e35c101d3b183710f934a0790c0d4a` (device post-restore
  hashes/sizes match 2/2). All six captured primary player baseline files were preserved
  byte-for-byte from the player baseline captures (device 6/6 match: DB `bfaef8fa…` 4096, DB-WAL
  `9ca926b6…` 148352, DB-SHM `224b61e4…` 32768, prefs `1a6d65ea…` 11101, playback_state
  `7c0a522d…` 446, extra_tags_index `25615106…` 2927); the three files touched by the fresh AVD boot
  before repair (DB-WAL 152472 `451ccde6…`, DB-SHM `ff6b28be…`, playback_state 445 `ede49667…`; DB
  main/prefs/extra_tags already matched; logical dump identical) were restored from those captures.
- **Preservation anomaly flagged, not silently repaired.** The player baseline primary captures
  differ from the preceding complete downloads tar: player DB is an empty schema (0 rows in all
  entity tables vs tar's 56 history / 11 named queues / 129 items / 2 playlists / etc.), player prefs
  have 184 keys with `setup_wizard_completed=false` (tar: 204 keys, setup complete), player
  playback_state is reset, and relative to the tar the crash logs, ML Kit/balloon/crash prefs and
  datatransport events are 0 B, `extra_formats/library.json` 0 B, and datastore
  equalizer/Glance/playback_state/widget_settings are 774/367/0/0 B (tar: 1287/524/78/51). Nothing
  ran the app between the verified downloads restore (17:42:34) and the player baseline capture
  (17:50:47), so this looks like emulator data loss across the non-graceful emulator stop. Per the
  mandate I preserved the player-captured primary files byte-for-byte and did NOT replace primary
  user data from the mismatching older snapshot; I restored only the explicitly ordered derived
  layout files from the tar, and left the remaining non-primary differences untouched (full table in
  `evidence/reconcile-proof.txt`). Subdirector needs to decide whether the older complete tar should
  be adopted for the emulator AVD. Side effect: first app launch showed the Library setup wizard
  (`setup_wizard_completed=false`); it was skipped via UI for the retest and restored by baseline.
- **Case 1b safe-failure incident (QA tooling error, disclosed).** The first bounded attempt used an
  IPv4-only app-UID iptables rejection; attempt 1 failed `no_audio_stream`, but attempt 2 connected
  over IPv6 (emulator `wlan0` has IPv6) and actually downloaded the audio for safe id
  `dQw4w9WgXcQ`, reaching `Encoding` 82 % before QA force-stopped the app to prevent completion. No
  download completed (`Done` never reached), no final output file/dir ever appeared, the temporary
  work directory `cache/downloads` was removed, the IPv4 rule and iptables were restored, and the app
  data was reset to my captured baseline tar with tree equality verified before the clean retry.
  The clean retry blocked the app UID on both iptables and ip6tables while system connectivity stayed
  online/validated; three real `no_audio_stream` failures occurred with attempts 1→2→3 and terminal
  `Failed` in the same process (PID 6151), no media downloaded.
- **QA environment vs baseline:** baseline prefs had Wi-Fi-only on; it was toggled off through
  Settings > Downloads for the network-gate scenarios and restored by the baseline tar. Network was
  toggled via `svc wifi disable/enable`, `svc data disable/enable` and restored/verified (settings,
  active default network, ping, iptables/ip6tables rule-lines all equal baseline). `adb root` was
  needed for iptables/ip6tables and reverted with `adb unroot` (shell uid 2000).
- **Transient cache scope:** baseline app-data tar matches the mandated preceding "complete" tar
  scope (`shared_prefs`, `databases`, `files`); transient `cache/*` entries (OkHttp cache, covers,
  Room lock, removed `cache/downloads`) changed with launches/resolution and are outside that scope;
  disclosed in QA_REPORT.
- **x86_64 emulator only / no POCO device**; MCP single session reused; no source fixes.
