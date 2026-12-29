# Tasks — queue-order-switch-fw12d

- [x] Capture baseline device state and verify populated data (11 named queues / 129 items / 2 playlists / 56 history / 52 playcounts / 220 events / 58 MediaStore audio rows / setup complete).
- [x] Build own pre-fix measurement DebugApk with temporary QSWTRACE trace logging and reproduce switch paths (shuffle off, shuffle on, randomize play-all, browsed then Resume, chain active switch) on `ssilencce-mcp` with silent rules; save logcat/UI evidence.
- [x] Root-cause the order jumps from trace evidence (preference-before-timeline stale render, non-coalesced intermediate publications, pinned viewedQueueId, two-step special-shuffle commands, stored-preview vs shuffled-final order).
- [x] Implement the single-source-of-truth fix (`queueTimelineQueueIdFlow` + pending binding gate + stale pass discard + loading/bridge QueueScreen gating + viewedQueueId reset + combined `MOVE_QUEUE_BLOCK` shuffle state).
- [x] Rebuild measurement DebugApk and verify before/after order stability on the emulator (unshuffled browsed resume bridge, shuffled browsed resume loading -> final, direct active switch loading -> final).
- [x] Restore exact baseline app data, sync, stop emulator gracefully (qemu exited, adb empty), release device lease with proof.
- [x] Remove all temporary instrumentation; format touched Kotlin files; run three-flavor shared compile gate green.
- [x] Self-review diff, write DOCS_DELTA.md / QA_REPORT.md and STATUS.
