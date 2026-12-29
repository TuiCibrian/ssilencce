# Tasks: Local user profile (F2)

## 1. Data and storage

- [x] 1.1 Add `UserProfileEntity` (`user_profile`, single row) and `UserProfileDao`; bump Room to
  v11 with `MIGRATION_10_11` registered in `MainModule`.
- [x] 1.2 Add `UserProfileStore` with ID/bio/favorite-lyric persistence and an internal avatar file
  (square crop, EXIF rotation, 512 px, compressed under a size cap).
- [x] 1.3 Add aggregate DAO queries for total listening time and recorded play days (streak).

## 2. Backup and restore

- [x] 2.1 Add profile JSON + avatar entries and the export path.
- [x] 2.2 Restore both tolerantly (absent archive entries, invalid JSON, unsafe names, wrong sizes);
  add the Profile restore category.

## 3. UI

- [x] 3.1 Optional setup-wizard Profile step (username, bio, photo picker, Skip).
- [x] 3.2 Home header avatar (monogram fallback) opening the profile destination.
- [x] 3.3 Compose PF1 profile screen: header, edit sheet, stats row, favorite cards, pinned lyric
  line, period selector and top lists, with empty states.
- [x] 3.4 "Set as favorite line" in the lyrics select-lines bar.
- [x] 3.5 English strings next to related labels.

## 4. Verification and docs

- [x] 4.1 Compile gate green.
- [x] 4.2 Self-review diff; write `DOCS_DELTA.md` with CODE_MAP/FEATURES/ADR-077 updates.
- [x] 4.3 Write `STATUS` = DONE.
