# fixer-offline-fw12c tasks

- [x] Diagnose the Case 4 offline-backoff stall from QA evidence and existing
      WorkDownloadManager/DownloadWorker/retry/constraint flow.
- [x] Fix the pump backoff wake race against authoritative persisted rows.
- [x] Gate claims/idle on the WorkManager-equivalent network policy (CONNECTED /
      Wi-Fi-only) and wake via connectivity callbacks; do not fail or retry-loop
      offline; preserve attempts, Retry/Cancel races and terminal rows.
- [x] Derive `DownloadWaitReason` on the live job feed (no Room schema change)
      and map queue/home UI rows truthfully with localized English strings.
- [x] Format touched Kotlin/KTS files.
- [x] Run the shared build gate for github/fdroid/playstore debug Kotlin compile.
- [x] Self-review the diff and write proposal/tasks/DOCS_DELTA/STATUS.
