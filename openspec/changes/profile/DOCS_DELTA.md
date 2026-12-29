# DOCS_DELTA — profile (run 7b, F2 local user profile)

Applied by this change: Room v10 → v11 with `user_profile` + `MIGRATION_10_11`, the local profile
store/avatar file, optional setup-wizard step, Home-header avatar, PF1 Compose profile screen,
pinned favorite lyric line, and profile backup/restore. No version, contributor, metadata or
non-English string changes.

## docs/CODE_MAP.md — new entries

- `data/model/UserProfile.kt` — local profile value.
  - **Purpose:** Carry the single listener identity between Room, the avatar file and Compose.
  - **Responsibilities:** Username, bio, derived avatar path/revision, pinned lyric line and its
    song title/artist; `hasAvatar`, `hasFavoriteLyric`, `monogram` and `hasIdentity` helpers.
  - **Inputs:** Values mapped from `UserProfileEntity` plus the internal avatar file.
  - **Outputs:** Immutable `UserProfile` values for the ViewModel, avatar composable and setup
    wizard.
  - **Dependencies:** Kotlin standard library only.
  - **Consumed by:** `UserProfileStore`, `ProfileViewModel`, `ProfileScreen`, `ProfileEditSheet`,
    `SetupWizardViewModel`, `HomeFragment`.
  - **Related files:** `data/local/room/UserProfileEntity.kt`, `data/local/profile/UserProfileStore.kt`.
  - **Notes:** Avatar bytes never enter this model or the database; `avatarPath` is a derived path,
    not persisted.

- `data/local/room/UserProfileEntity.kt` — single-row `user_profile` Room table.
  - **Purpose:** Persist the local username, bio, avatar revision and pinned lyric line.
  - **Responsibilities:** `id` (fixed 1), `username`, `bio`, nullable favorite lyric fields,
    `avatar_updated_at` and `updated_at`.
  - **Inputs:** Values written by `UserProfileStore` and backup restore.
  - **Outputs:** One optional profile row.
  - **Dependencies:** Room.
  - **Consumed by:** `UserProfileDao`, `UserProfileStore`, `BackupHelper`.
  - **Related files:** `core/SsilencceDatabase.kt` (v11, `MIGRATION_10_11`), `UserProfileDao.kt`.
  - **Notes:** The avatar is an internal JPEG; only its revision timestamp is stored here.

- `data/local/room/UserProfileDao.kt` — DAO for the single local profile.
  - **Purpose:** Read/update the fixed-row profile and its pinned lyric/avatar revision.
  - **Responsibilities:** `profile()`, `upsert`, `updateFavoriteLyric`, `updateAvatarTimestamp`,
    `clear`.
  - **Inputs:** Entity values, lyric source strings, timestamps.
  - **Outputs:** The optional stored profile and row updates.
  - **Dependencies:** Room.
  - **Consumed by:** `UserProfileStore`, `BackupHelper`, `MainModule`.
  - **Related files:** `UserProfileEntity.kt`, `SsilencceDatabase.kt`.
  - **Notes:** All queries are suspend-only and use the fixed id `1`.

- `data/local/profile/UserProfileStore.kt` — profile identity and internal avatar storage.
  - **Purpose:** Own the local profile lifecycle and keep image bytes out of Room.
  - **Responsibilities:** Read/save username/bio, center-crop and EXIF-rotate a picked image,
    downscale to 512 px, JPEG-compress under the 300 KiB cap, write
    `files/profile/avatar.jpg` atomically, set/clear/restore the avatar, save/clear the pinned lyric
    line, and restore a validated profile/avatar entry.
  - **Inputs:** Context, `UserProfileDao`, photo-picker `Uri`, lyric text/title/artist,
    `UserProfileBackupEntry`, avatar `InputStream`.
  - **Outputs:** `UserProfile` values, Boolean save/restore results, `avatarFile`.
  - **Dependencies:** Room DAO, `BitmapFactory`/`Bitmap`/`ExifInterface`, `Files.move`, coroutine IO.
  - **Consumed by:** `ProfileViewModel`, `SetupWizardViewModel`, `LyricsViewModel`, `BackupHelper`,
    `HomeFragment`.
  - **Related files:** `UserProfileEntity/Dao.kt`, `data/model/UserProfile.kt`,
    `util/backup/BackupEntryModels.kt`.
  - **Notes:** Identity and lyric rows are created on demand; a row may exist with empty
    username/bio when only an avatar or lyric line is set.

- `ui/screen/profile/ProfileModels.kt` — profile UI/statistics models.
  - **Purpose:** Keep the profile screen state and ranked rows explicit.
  - **Responsibilities:** `ProfileStats`, ranked song/album/artist/genre, favorites, top lists and
    `ProfileUiState` (loading/saving/period).
  - **Inputs:** Values derived by `ProfileStatistics` and `ProfileViewModel`.
  - **Outputs:** State rendered by `ProfileScreen`.
  - **Dependencies:** `Song`, `ListeningPeriod`, `UserProfile`.
  - **Consumed by:** `ProfileScreen`, `ProfileViewModel`.
  - **Related files:** `ProfileStatistics.kt`.
  - **Notes:** No Android/Room imports beyond the shared model types.

- `ui/screen/profile/ProfileStatistics.kt` — pure profile derivations.
  - **Purpose:** Keep streak/favorites/top-list rules deterministic and Android-free.
  - **Responsibilities:** Current-day streak with a yesterday grace day; ranked songs, albums
    (grouped by album id), artists (with cover lookup from song stats) and genres; all-time
    favorites.
  - **Inputs:** `SongPlayStat`/`ArtistPlayStat` lists and recorded local day strings.
  - **Outputs:** Ranked/favorite model rows.
  - **Dependencies:** Kotlin/Java time only.
  - **Consumed by:** `ProfileViewModel`.
  - **Related files:** `ProfileModels.kt`.
  - **Notes:** Uses the existing 100-row play-statistics window; top lists show the first five.

- `ui/screen/profile/ProfileViewModel.kt` — profile state and aggregation.
  - **Purpose:** Load the profile and existing statistics off the main thread, cache period lists
    and persist edits.
  - **Responsibilities:** First load (profile, total listening time, streak, library count,
    all-time favorites), period-specific top lists with a per-period cache, `saveProfile`,
    `clearFavoriteLyric`, one-off message events.
  - **Inputs:** `Repository`, `UserProfileStore`, `PlayCountDao`, `PlayEventDao`, picked avatar
    `Uri`, edit fields.
  - **Outputs:** `ProfileUiState`, message resource events.
  - **Dependencies:** Repository play-stat functions, profile store, Room aggregate DAOs.
  - **Consumed by:** `ProfileScreen`.
  - **Related files:** `ProfileModels.kt`, `ProfileStatistics.kt`.
  - **Notes:** Every aggregation runs on `Dispatchers.IO`; no polling/observers and no work after
    the screen's ViewModel is cleared.

- `ui/screen/profile/ProfileFragment.kt` — navigation host for the Compose profile.
  - **Purpose:** Host `ProfileScreen` on the `nav_profile` destination.
  - **Responsibilities:** Compose view, shared-axis transition, window insets and bottom
    navigation margin.
  - **Inputs:** Backpress dispatcher.
  - **Outputs:** Profile Compose tree.
  - **Dependencies:** `AbsMainActivityFragment`, `SsilencceTheme`, `ProfileScreen`.
  - **Consumed by:** `navigation/graph_main.xml`.
  - **Related files:** `ProfileScreen.kt`.
  - **Notes:** No menu actions; the Compose top bar owns back/edit.

- `ui/screen/profile/ProfileScreen.kt` — PF1 Compose profile screen.
  - **Purpose:** Render the Aurora-glass profile header, stats row, favorites cards, pinned lyric
    line and period-scoped top lists.
  - **Responsibilities:** Header avatar/username/bio, edit action, three stat cells, top
    song/album/artist/genre cards, favorite-line card with clear action, week/month/year/all chips
    and top-five song/artist/album lists, loading and empty states.
  - **Inputs:** `ProfileUiState`, `ProfileViewModel`, edit callbacks.
  - **Outputs:** Profile UI and edit-sheet invocation.
  - **Dependencies:** `CollapsibleAppBarScaffold`, `ProfileAvatar`, Coil album covers,
    `AuroraDesign`, existing `asReadableDuration`, `ListeningPeriod` labels.
  - **Consumed by:** `ProfileFragment`.
  - **Related files:** `ProfileEditSheet.kt`, `ProfileModels.kt`, `res/layout/item_toolbar_profile_avatar.xml`.
  - **Notes:** Top-list rows are display-only in this version; no new queue/player actions.

- `ui/screen/profile/ProfileEditSheet.kt` — profile edit bottom sheet.
  - **Purpose:** Edit username, bio and avatar without storage permissions.
  - **Responsibilities:** `PickVisualMedia` photo picker, avatar preview/remove, length-capped
    username/bio fields, save/cancel, local-only note.
  - **Inputs:** Current `UserProfile`, saving flag, callbacks.
  - **Outputs:** Save request with the picked `Uri`/remove flag.
  - **Dependencies:** Material 3 `ModalBottomSheet`, `ProfileAvatar`, `UserProfileStore` limits.
  - **Consumed by:** `ProfileScreen`.
  - **Related files:** `ProfileAvatar.kt`, `UserProfileStore.kt`.
  - **Notes:** The picker copies the image immediately through `UserProfileStore`; no persisted
    storage grant or permission is requested.

- `ui/component/compose/profile/ProfileAvatar.kt` — circular profile avatar.
  - **Purpose:** Show the internal avatar or the username monogram/person fallback.
  - **Responsibilities:** Coil load from `avatarPath` with revision cache keys, circular clip and
    border, fallback monogram with theme colors, fallback person glyph.
  - **Inputs:** `UserProfile`, size.
  - **Outputs:** Avatar composable.
  - **Dependencies:** Coil 3, `AuroraDesign`, Material theme.
  - **Consumed by:** `ProfileScreen`, `ProfileEditSheet`, `SetupWizardScreen`.
  - **Related files:** `data/model/UserProfile.kt`.
  - **Notes:** No network request; the file is internal.

- `res/layout/item_toolbar_profile_avatar.xml` — Home toolbar avatar action view.
  - **Purpose:** Show the avatar/monogram/person glyph in the Home header.
  - **Responsibilities:** 44 dp touch target, circular `ShapeableImageView`, monogram `TextView`
    and placeholder person icon.
  - **Inputs:** Bound by `HomeFragment`.
  - **Outputs:** Tappable header avatar.
  - **Dependencies:** `CircularShapeAppearance`, `bg_profile_monogram`.
  - **Consumed by:** `HomeFragment`.
  - **Related files:** `HomeFragment.kt`, `ProfileAvatar.kt`.
  - **Notes:** Click opens `nav_profile`; state refreshes on resume.

- `res/drawable/bg_profile_monogram.xml` — oval monogram background using
  `colorPrimaryContainer`.

- `docs/architecture/ADR-077-local-user-profile.md` — records the Room v11 single-profile decision,
  internal avatar file, setup/Home/PF1 surfaces, statistics derivation and profile backup.

## docs/CODE_MAP.md — updated entries

- `core/SsilencceDatabase.kt` — change “Room database (v10) with 13 entities” to “Room database
  (v11) with 14 entities”; document `user_profile` and `MIGRATION_10_11` (avatar bytes are an
  internal file; only the revision timestamp is stored).
- `MainModule.kt` — add the `MIGRATION_10_11` registration, `UserProfileDao` factory,
  `UserProfileStore` single, `ProfileViewModel`, and the profile store parameters for
  `SetupWizardViewModel`/`LyricsViewModel`; update the “Room database (v10)” text to v11.
- `data/local/room/PlayCountDao.kt` — document `totalListeningTime()` (SUM of duration ×
  play_count; approximate full-track listening time).
- `data/local/room/PlayEventDao.kt` — document `playedDays()` (distinct local calendar days from
  play events, used by the profile streak).
- `util/BackupHelper.kt` — add profile to the backup/restore lists, the injected
  `UserProfileDao`/`UserProfileStore`, and the `profile/user_profile.json` +
  `profile/avatar.jpg` entries; mention the 2 MiB profile entry bound and tolerant restore.
- `util/backup/BackupArchivePolicy.kt` — add `PROFILE_PATH`, `PROFILE_FILE`,
  `PROFILE_AVATAR_FILE` and the `RestoreEntryKind.Profile` classification.
- `util/backup/BackupEntryModels.kt` — add `UserProfileBackupEntry` and the entity conversion.
- `util/RestoreSummary.kt` — add the `Profile` entry kind.
- `ui/screen/setup/SetupWizardScreen.kt` / `SetupWizardViewModel.kt` / `SetupWizardActivity.kt` —
  document the optional Profile step (username/bio/Photo Picker, per-step Skip, avatar saved only
  when the wizard is finished).
- `ui/screen/library/home/HomeFragment.kt` — document the Home-header avatar action view
  (avatar/monogram/person) opening `nav_profile` and refreshing on resume.
- `ui/screen/lyrics/LyricsViewModel.kt` and `InlineLyrics.kt` — document
  `setFavoriteLyricLine`/`profileMessage` and the “Set as favorite line” selection action.
- `ui/component/compose/lyrics/LyricsSelectionBar.kt` — document the fifth selection action.
- `ui/screen/MainActivity.kt` — document `nav_profile` hiding the player bottom sheet (and bottom
  navigation in the legacy shell).
- `res/navigation/graph_main.xml` — document the `nav_profile` destination.
- `res/values/strings.xml` — document the English profile/setup/backup/favorite-line strings.
- `res/values/ids.xml` — document `action_profile`.

## docs/FEATURES.md

Add under `## 10. Metadata & Info`, after the **Play statistics** bullet:

```
- **Local profile** - One local listener profile created in an optional setup-wizard step
  (Skip allowed) and opened by tapping the avatar in the Home header. The PF1 Compose screen shows
  a big avatar/username/bio header, a stats row (approximate time listened, current day streak,
  library size), all-time favorite cards (top song, album, artist and genre), a pinned favorite
  lyric line, and top song/artist/album lists with this week/this month/this year/all time
  periods. The edit action opens a sheet with the system photo picker (no storage permission),
  username and bio; without a photo the avatar is the username monogram. Unknown data shows
  explicit empty states. Everything is derived from existing play counts, play events and history
  on an IO thread and cached per period; there is no network use, polling or work while hidden.
```

In every **Backup/restore** bullet, replace the content list and “all eleven content types” with:

```
ZIP backups of settings, the local profile (row plus internal avatar file), playlists (M3U),
favorites, play counts, named queues, per-file resume positions, per-song speed and pitch, per-song
Now Playing background colors, lyrics cache, song notes and custom artist images; restore is
selective (a picker over all twelve content types, nothing preselected)...
```

and append to the backup detail paragraph:

```
The local profile is written as `profile/user_profile.json` plus `profile/avatar.jpg` (only when a
profile row exists); restore accepts either entry independently, validates the avatar as a bounded
(≤2 MiB) ≤512 px image, and tolerates archives without profile entries.
```

## docs/MISSING_FEATURES.md

No change: the profile was not listed as a missing feature; no bullet is removed.

## docs/agents/domain.md

- Change “75 ADRs, ADR-001 through ADR-075” to “77 ADRs, ADR-001 through ADR-077”.
- Append to the ADR chain: “ADR-076 unifies the named playing queue and ADR-077 adds the single
  local user profile (Room v11 `user_profile`, internal avatar file, optional setup step, PF1
  screen, pinned lyric line and profile backup).”

## AGENTS.md

- Change the database sentence to “Room database (v11) with 14 entities” and append “v11 adds the
  single-row `user_profile` table and `MIGRATION_10_11`; the avatar is an internal file and only its
  revision timestamp is stored.”
- Add `data/local/profile/` to the data-layer map (profile store/avatar).
- Add `ui/screen/profile/` to the UI map (PF1 profile screen/edit sheet/statistics/ViewModel).
- Extend the Home and setup-wizard entries with the header avatar and optional Profile step.
- Extend the lyrics entry with “Set as favorite line”.
- Extend the backup entry with `profile/user_profile.json` + `profile/avatar.jpg`.

## docs/architecture/ADR-077-local-user-profile.md (new)

```markdown
# ADR-077: Local user profile

## Status

Accepted.

## Context

F2 asks for an optional local identity (user choice 3A) that gives the listener a place for a
name, bio, avatar, pinned lyric line and personal listening summary. The app already records
aggregate play counts, play events and history but has no identity surface. The profile must stay
local (no account/network), must not bloat the database with image bytes, and must survive backups.

## Decision

- Add Room v11 with one `user_profile` table. The row is optional and fixed to id 1; `MIGRATION_10_11`
  creates it without touching existing data.
- Persist username, bio, the pinned lyric line and its source title/artist, plus an avatar revision
  timestamp. The avatar image is a center-cropped, EXIF-oriented, 512 px JPEG stored atomically at
  `files/profile/avatar.jpg` and compressed under 300 KiB. No image bytes or absolute path are
  stored in Room; the UI derives the path from the internal file.
- Creation is an optional setup-wizard step with Skip; finishing the wizard persists the fields.
  The Home-header avatar opens the PF1 Compose profile screen, whose edit sheet uses the system
  Photo Picker (no storage permission) and accepts username/bio changes.
- Statistics are derived from existing data: approximate listening time from aggregate
  duration×play_count, current streak from recorded play-event days (with a one-day grace), library
  size from the visible library, and all-time favorites plus period-scoped top song/artist/album
  lists. Aggregation runs on IO and is cached per period; there is no polling or hidden work.
- "Set as favorite line" is added to the shared lyrics selection bar; the pinned line is shown on
  the profile and can be cleared there.
- Backup writes `profile/user_profile.json` and `profile/avatar.jpg`; restore handles each entry
  independently, validates the image bounds/size and tolerates absent profile entries.

## Consequences

- Existing databases upgrade with one table creation; no existing table is rewritten.
- The profile is local-only and omitted when the user skips every identity field.
- Avatar changes invalidate Coil memory/disk keys through the revision timestamp.
- Top lists reuse the existing 100-row statistics window, so very large libraries use the same
  ranking semantics as Top Tracks/Top Artists; top lists show five rows.
- Profile backups add two archive entries and one restore category; older archives restore exactly
  as before.
```

## Decisions

- Profile screen default period is **All time**; the selector exposes week, month, year and all
  time (the enum's Last 12 months value is intentionally not exposed by the profile).
- Top lists show the first **five** rows to fit PF1 without a nested scroll.
- “Time listened” is an approximation: the sum of each recorded song duration × its play count;
  partial plays count as full duration because no listened-duration table exists.
- “Current day streak” counts today when played, otherwise starts at yesterday; a missed full day
  breaks the streak. Streak data begins with the existing play-event table (v7).
- A profile row is created only when something is saved (identity, avatar or favorite lyric); an
  avatar-only/lyric-only row shows the default name/bio until edited.
- Top-list rows are display-only in this version (no new queue/player actions), keeping this
  change independent from the queue-unify work.

## Verification note

The compile gate (`:app:compileGithubDebugKotlin`) was run through
`.orchestra/build-gate.ps1` and passed. No emulator/device QA was performed by this worker.
