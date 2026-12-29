# fixer-photo-restore8 tasks

- [x] Split profile identity and avatar restore entry kinds (`Profile` /
      `ProfilePhoto`) without changing archive paths.
- [x] Add the independent `Profile photo` restore picker type using the existing
      English string.
- [x] Dispatch avatar restore separately, preserving the 2 MiB/512 px avatar
      validation and the profile identity restore.
- [x] Keep exact ZIP avatar/profile paths, UI customization validation and old
      run-7b archives compatible.
- [x] Update media-backup DOCS_DELTA decision and content-type count; write this
      change's DOCS_DELTA; run the compile gate.
