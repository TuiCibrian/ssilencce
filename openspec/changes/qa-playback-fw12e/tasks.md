# Tasks — `qa-playback-fw12e`

- [x] Read protocol, brief, kit QA_COMMON/apks.json and playback-interrupt emulator checklist.
- [x] Start only AVD `ssilencce-mcp` (default GPU, `-no-audio`) via own copy of `mcp-emulator.ps1`; apply stream 3 volume 0 + mute.
- [x] Verify local final DebugApk SHA256 matches manifest; capture populated baseline raw tar/logical dumps/prefs/settings/MediaStore BEFORE install; install `-r` only and verify device base.apk hash.
- [x] Record baseline zero-volume/mute policy preferences (`pause_on_zero_volume=false`, `prevent_playback_when_muted=false`); tested policy while muted (PLAY_BLOCKED_MUTED, MUTE_POLICY_PAUSE screen-on).
- [x] Case 1: background + screen off >=10 min, deviceidle force-idle, make-uid-idle, standby bucket restricted attempt; playback/FGS continuity — **FAIL** (FGS denied at natural queue-end NextQueue switch; service destroyed by app idle at 19:18:38, playback stopped 4m12s after screen off).
- [x] Case 2: transient audio focus pauses and resumes; can-duck only lowers volume (AudioService VolumeShaper 1.0→0.2, stays PLAYING); extra permanent focus loss pauses and stays paused — **PASS** (ducks app callback not delivered on Android 16 emulator; documented).
- [x] Case 3: two becoming-noisy broadcasts, headset route flap and Bluetooth disconnect flap with speaker output all ignored/recorded; real active-output loss not simulable on AVD — **PASS** (limitation documented).
- [x] Case 4: abrupt background process death (root SIGKILL after `am kill` proved unable to kill FGS) then restart; `PROCESS_RESTARTED` + `SESSION_RECOVERY` + resumed PLAYING; deliberate pause stayed PAUSED — **PASS**.
- [x] Case 5: Settings > Advanced > Playback diagnostics entries with cause/time/screen/visibility/output; Copy/Share/Clear; bounded size 200 lines / max 175 chars after 215 events — **PASS**.
- [x] Remove own helper package/fixtures; restore affected system settings and exact full baseline; verify raw hash/tree/logical equality/MediaStore; guest sync; app stopped.
- [x] Stop emulator gracefully with own helper, wait actual qemu exit <=60 s (21 s), confirm adb devices empty; write `.orchestra/DEVICE_RELEASED`.
- [x] Write `QA_REPORT.md`, `QA_SUMMARY.json`, `DOCS_DELTA.md`, `STATUS`.
