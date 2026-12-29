# Docs delta — fixer-folder-filter (run 7 A4 runtime fix)

## Root cause (A4 ghost filter in folder counts / Play all)

- `GhostMode.buildFolderSelection()` built each subtree pattern as `escapeLike("$folder/%")`.
  `escapeLike()` exists to escape literal SQL `LIKE` data (`\`, `%`, `_`), so it also escaped the
  appended `/%` subtree wildcard to a literal `\%`.
- With `ESCAPE '\'`, `NOT LIKE '<folder>\%'` only matches a song path literally ending in `%`,
  so no ghost song was excluded. The folder tree is built from the normal song query
  (`SpecialRepository.folderTree()` -> `songRepository.songs()`), which uses this exclusion
  selection, so Rock kept its full 7-song count, `Sub One` stayed listed, and folder Play all
  included ghost media ids 433/434 even though `ghost_mode_enabled=true` and
  `ghost_folders=["/storage/emulated/0/Music/QA7Rock/Rock/Sub One"]` were persisted.

## Change (only `app/src/main/java/com/ssilencce/util/GhostMode.kt`)

- Escape the literal folder path first, then append the `/` separator and `%` wildcard outside
  `escapeLike`: `folders.map { escapeLike(it) + "/%" }`.
- The exclusion selection is now `DATA NOT LIKE '<escaped folder>/%' ESCAPE '\'` (subtree
  excluded), and the ghost-search inclusion selection is the matching `LIKE` subtree. Folder
  names containing `%`, `_` or `\` remain literal data.
- No other file changed; no interface, preference, PIN or UI change.

## Preserved behaviors

- Ghost policy semantics unchanged: exclusion for every normal library query (songs, playlists,
  genres, smart lists, folder tree/counts, folder Play all queue), inclusion only for ghost
  search; `isGhostPath`/`isGhostSong` list filters and direct ID/path lookup behavior untouched.
- PIN/session unlock, folder normalization, add/remove/enable preferences and all settings UI
  untouched.
- Recursive folder Play all/shuffle set, source-named queue, cached non-main-thread
  `FolderTree` counts and all other integrated run-7 behavior untouched.

## Shared gate

- Parent shared compile PASS (26 s) on the frozen owner set plus the queue-edge fix:
  `orchestra/logs/run7-shared-addenda-compile-green.log`. Source remained frozen; full
  assemble+lint follows docs-sync-2.

## Documentation delta

- `docs/CODE_MAP.md` — append to the `util/GhostMode.kt` Notes: "Folder selections escape only the
  literal folder path and append the `/%` subtree wildcard outside the escaping, so exclusion
  (`NOT LIKE`) and ghost-search inclusion (`LIKE`) cover the whole subtree and folder-tree
  counts/Play all honor ghost folders."
- `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, ADRs, `AGENTS.md`: no change (runtime correction
  of existing ghost-mode filtering; no new setting, screen, schema or architectural decision).
