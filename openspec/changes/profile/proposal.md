# Proposal: Local user profile (F2)

## Why

The app has rich play statistics and history but no local identity or place that summarizes the
listener. Roadmap F2 asks for one local profile (user choice 3A) with a PF1 layout, reachable from
the Home header and included in backups. Everything stays local: no account, no network.

## What Changes

- Add a single-row Room `user_profile` table (username, bio, avatar revision, favorite lyric
  line/source, timestamps) and `MIGRATION_10_11`; bump the database to v11.
- Store the avatar as a cropped, compressed, size-capped internal file (`files/profile/avatar.jpg`),
  never in the database.
- Add an optional setup-wizard Profile step with Skip; saving the wizard persists the profile.
- Add a Compose Aurora profile screen (PF1): big avatar/username/bio header, stats row (time
  listened, current day streak, library size), all-time favorite cards (top song, album, artist,
  genre and pinned lyric line), and top song/artist/album lists with a week/month/year/all period
  selector. Statistics keep being derived from existing play counts, play events and history.
- Add the profile avatar to the Home header; tapping it opens the profile. The profile edit action
  changes the avatar through the system photo picker (no storage permission), username and bio.
- Add "Set as favorite line" to the lyrics select-lines bar and show/clear the pinned line in the
  profile.
- Include the profile row and avatar in backup/restore; restore tolerates archives without them.
- No network, no new permissions, no polling, and no work while the screen is hidden.

## Impact

- New: `user_profile` entity/DAO, `UserProfileStore`, profile ViewModel/screen/avatar composable,
  toolbar avatar layout.
- Modified: database v11 + migration registration, Koin modules, `PlayCountDao`/`PlayEventDao`
  aggregates, backup archive policy/helper/entry models, setup wizard, Home fragment, navigation
  graph, lyrics selection bar/ViewModel, English strings.
