# backup-big-videos-r13 tasks

- [x] Raise song-video clip entry limit to `SongVideoStore.MAX_BYTES` in backup creation and restore; keep other media at 20 MiB.
- [x] Separate song-video bytes and entry count from the 100 MiB / 1000-entry non-video limits, keeping actual-bytes enforcement and all other checks.
- [x] Stream clips as uncompressed STORED ZIP entries without loading clips into memory; keep cancellation cleanup and atomic clip restore.
- [x] Add free-space checks before writing where knowable and before/during restore, with clear no-space messages.
- [x] Keep unselected song-video entries skipped without writing; keep share staging bounded and explain too-large backups saved correctly.
- [x] Show approximate song-video size in the manual backup extra picker (off main thread); keep extra off by default and scheduled backups unchanged.
- [x] Update the 20 MiB/skipped strings and document Spanish text/changed strings/old-app compatibility in DOCS_DELTA.md.
- [x] Format touched Kotlin, pass serial three-flavor compile gates, self-review diff, and write STATUS.
