# profile-insights — docs delta

## Change

Profile P4 extras on top of the integrated profile-hub and lyric-card:

- Year in music card + five-page 9:16 full-screen story (progress segments, tap/next/previous,
  close, per-page PNG share on the last page) with hours, top song/plays, new artists + first
  discovery date, peak weekday/hour and achievements earned this year.
- Local achievements catalog (10 entries) computed from play events/counts; earned/locked grid
  with progress.
- Overflow **Share profile card**: 4:5 PNG with avatar, name, hours, streak, top song, top artist
  and the three top artists (share + optional gallery save).
- Up to five rotating favorite lyric lines (8 s while resumed, reduced-motion aware, manual tap,
  remove/reorder). Extras live in `files/profile/favorite_lyrics.json`; the existing Room column
  mirrors the first line and backups carry the full list.
- Discovery dates (`Since <date>`) in favorites/top rows and a Discoveries list.
- When you listen: local 7x24 monochrome heatmap with peak text and empty state.
- The three reserved profile sections are now implemented, so show/hide/reorder already covers
  them. No Room schema change; all reads happen when the profile opens, off the main thread.

## Doc updates

### docs/FEATURES.md

Add under **10. Metadata & Info**, immediately after the existing **Local profile** bullet:

- **Profile insights** - The profile adds a **Year in music** card that opens a five-page 9:16
  story with progress segments, tap left/right navigation and a close action: hours listened this
  year (play events joined with the aggregate song duration), top song with plays, new artists
  with the first discovery and its date, peak weekday/localized hour, and the achievements earned
  this year. The last page renders the current page as a 9:16 PNG through `ShareCardRenderer` and
  opens the share sheet. A local, network-free **Achievements** catalog (7/30/100-day streaks,
  10/100/500 hours, 100/1000 songs, 50 artists, first favorite lyric) is derived from the existing
  play tables and shown as an earned/locked grid with per-metric progress. The overflow offers
  **Share profile card**, a 4:5 PNG with the avatar/monogram, name, hours, streak, top song, top
  artist and the three top artists (share, plus gallery save on Android 10+). Up to five favorite
  lyric lines rotate every eight seconds only while the profile is resumed and no overlay is open;
  tapping advances manually, reduced motion (system animator scale 0) disables rotation and the
  crossfade, and a manage dialog removes or reorders lines. The existing single pinned column keeps
  the first line for compatibility and the extras live in `profile/favorite_lyrics.json`; backups
  carry the full list and older archives fall back to the single columns. First-play timestamps
  add `Since <date>` labels to favorite/top song and artist rows and power a Discoveries list.
  A **When you listen** section shows a monochrome 7x24 local weekday/hour heatmap, the peak
  weekday and localized time, a less/more legend and an empty state. The Year in music,
  Achievements and When you listen sections are now implemented and default to visible in the
  profile-hub order/visibility editor. Values are derived from existing play events/counts when
  the profile opens on an IO thread; there is no polling, no network use and no Room schema change.

### docs/CODE_MAP.md

Add new entries (existing Purpose / Responsibilities / Inputs / Outputs / Dependencies / Consumed
by / Related files / Notes format):

- `core/model/profile/ProfileAchievements.kt` - Local achievement catalog and evaluation.
  - **Purpose:** Define the 10 profile achievements and their progress from existing statistics.
  - **Responsibilities:** Metric families (streak/hours/songs/artists/favorite lyric), targets,
    title/icon resources, `AchievementMetrics`, `AchievementStatus.progress` and
    `AchievementCatalog.evaluate` (earned when current >= target).
  - **Inputs:** `AchievementMetrics` from `ListeningInsightsStore`.
  - **Outputs:** Ordered `List<AchievementStatus>`.
  - **Dependencies:** `R.string`/`R.drawable`, Compose `@Immutable`.
  - **Consumed by:** `ProfileViewModel`, `ProfileInsightsSections`, `ProfileRecapStory`.
  - **Related files:** `data/local/profile/ListeningInsightsStore.kt`.
  - **Notes:** No storage and no network; the pinned lyric is the only non-numeric metric.

- `data/model/FavoriteLyricLine.kt` - One pinned profile lyric.
  - **Purpose:** Carry the line plus optional title/artist through the UI, JSON file and backup.
  - **Responsibilities:** `@Serializable` value, `hasSource`, `MAX_LINES = 5`.
  - **Inputs/Outputs:** Line text + source strings.
  - **Dependencies:** kotlinx.serialization.
  - **Consumed by:** `UserProfileStore`, `ProfileViewModel`, `ProfileFavoriteLyricCarousel`,
    `BackupEntryModels`.
  - **Related files:** `profile/UserProfileStore.kt`, `profile/BackupEntryModels.kt`.

- `data/local/profile/ListeningInsightsStore.kt` - Read-only profile insights queries.
  - **Purpose:** Compute the year recap, achievements, heatmap and discovery dates when the
    profile opens.
  - **Responsibilities:** `yearOverview` (year listening time, plays, new/first artist, peak),
    `heatmap` (all-time, ISO weekday normalized), `recentDiscoveries`, `achievements`
    (lifetime/year metrics, longest streak), `songFirstPlayed`, `artistFirstPlayed`; all queries
    on `Dispatchers.IO`.
  - **Inputs:** `PlayEventDao`, `PlayCountDao`, year/now.
  - **Outputs:** `YearListeningOverview`, `AchievementSnapshot`, `HourWeekdayPlayCount` and
    discovery maps.
  - **Dependencies:** `AchievementMetrics`.
  - **Consumed by:** `ProfileViewModel`.
  - **Related files:** `PlayEventDao.kt`, `ProfileAchievements.kt`.
  - **Notes:** No caching or background work; SQLite `%w` (0 = Sunday) is converted to ISO.

- `ui/component/compose/sharecard/ProfileShareCard.kt` - Profile card and recap page drawing.
  - **Purpose:** Render the shareable 4:5 profile card and 9:16 recap pages without a composition.
  - **Responsibilities:** `ProfileShareCardSpec`/labels, `drawProfileShareCard` (avatar or
    monogram, name/bio, hours/streak panels, top song/artist, three artists, app footer),
    `ProfileRecapPageSpec`, `drawProfileRecapPage` (eyebrow, auto-fitting headline, body, detail,
    page label), centered text measurement and backdrop.
  - **Inputs:** Preloaded `ImageBitmap` avatar and localized strings.
  - **Outputs:** Draw commands for `ShareCardRenderer`.
  - **Dependencies:** Compose draw/text APIs.
  - **Consumed by:** `ProfileShareCardSheet`, `ProfileRecapStory`.
  - **Related files:** `ShareCardRenderer.kt`, `ShareCardStore.kt`.
  - **Notes:** Same code draws the scaled preview and the full-resolution PNG.

- `ui/screen/profile/ProfileCommonUi.kt` - Shared profile section surfaces.
  - **Purpose:** Keep the glass card, section title, muted color and empty card in one place.
  - **Responsibilities:** Aurora/Material fallbacks for `ProfileGlassCard`, `ProfileSectionTitle`,
    `ProfileEmptyCard`, `profileMutedColor`.
  - **Consumed by:** `ProfileScreen`, `ProfileInsightsSections`, `ProfileFavoriteLyricCarousel`.

- `ui/screen/profile/ProfileFavoriteLyricCarousel.kt` - Rotating pinned lines.
  - **Purpose:** Show and manage up to five favorite lyric lines.
  - **Responsibilities:** 8 s rotation only while resumed/active and motion is allowed, manual
    tap advance, page dots, remove/manage actions, remove/reorder dialog.
  - **Inputs:** `List<FavoriteLyricLine>`, remove/move callbacks, `active`.
  - **Outputs:** Compose card/dialog; callbacks into `ProfileViewModel`.
  - **Dependencies:** lifecycle observer, system animator scale, `AuroraDesign`.
  - **Consumed by:** `ProfileScreen`.

- `ui/screen/profile/ProfileInsightsSections.kt` - Profile insight blocks.
  - **Purpose:** Year card, achievements grid, heatmap and discoveries list.
  - **Responsibilities:** `ProfileYearInMusicCard`, `ProfileAchievementsSection` (earned/locked
    grid + progress), `ProfileWhenYouListenSection` (7x24 heatmap, peak, legend, empty state),
    `ProfileDiscoveriesSection`, `ProfileSinceLabel` and localized date/time/weekday helpers.
  - **Inputs:** `ProfileRecap`, `AchievementStatus`, `ProfileHeatmapCell`, `ProfileDiscovery`.
  - **Outputs:** Compose blocks.
  - **Dependencies:** `ProfileCommonUi`, `AuroraDesign`, `java.time`.
  - **Consumed by:** `ProfileScreen`.

- `ui/screen/profile/ProfileRecapStory.kt` - Full-screen Year in music story.
  - **Purpose:** Read the five recap pages and share the current page.
  - **Responsibilities:** 9:16 dialog, progress segments, previous/next tap zones, close/back,
    localized page specs, last-page Share rendered at 1080x1920 through `ShareCardRenderer` and
    staged with `ShareCardStore`; single empty page without year data.
  - **Inputs:** `ProfileRecap`, dismiss callback.
  - **Consumed by:** `ProfileScreen`.
  - **Related files:** `ProfileShareCard.kt`, `ProfileInsightsSections.kt`.

- `ui/screen/profile/ProfileShareCardSheet.kt` - Profile card editor.
  - **Purpose:** Preview, share and optionally save the 4:5 profile card.
  - **Responsibilities:** Load the internal avatar off-main (sampled to 512 px), build the spec
    from profile/stats/favorites/top artists, render 1080x1350 PNG, share chooser and gallery save
    on Android 10+.
  - **Inputs:** `UserProfile`, `ProfileStats`, `ProfileFavorites`, top artists.
  - **Consumed by:** `ProfileScreen` overflow.

Update existing entries:

- `data/local/room/PlayEventDao.kt` - add range/insight queries: `playCountBetween`,
  `listeningTimeBetween` (events joined with aggregate duration), `distinctSongCount`,
  `distinctSongCountBetween`, `distinctArtistCount`, `hourWeekdayPlays`, `recentArtistDiscoveries`,
  `artistsDiscoveredBetween`, `songFirstPlays`, `artistFirstPlays`, `playedDaysBetween`, plus the
  `HourWeekdayPlayCount`/`ArtistFirstPlay`/`SongFirstPlay` rows.
- `data/local/profile/UserProfileStore.kt` - owns up to five favorite lyric lines in
  `profile/favorite_lyrics.json`; the first line mirrors the Room column, `saveFavoriteLyric`
  prepends/dedupes/caps, and `remove`/`move`/restore update file and column. Profile restore also
  restores the full list from `UserProfileBackupEntry.favoriteLyrics` (older archives fall back to
  the single columns).
- `util/backup/BackupEntryModels.kt` - `UserProfileBackupEntry.favoriteLyrics` (default empty).
- `util/BackupHelper.kt` - the profile backup entry includes `userProfileStore.favoriteLyrics()`.
- `core/model/profile/ProfileSections.kt` - `year_in_music`, `achievements` and
  `when_you_listen` are now `implemented = true`.
- `ui/screen/profile/ProfileModels.kt` - add `firstPlayedAt` to ranked songs/artists,
  `ProfileHeatmapCell`, `ProfileDiscovery`, `ProfileRecap`, and the new `ProfileUiState` fields
  (`favoriteLyrics`, `achievements`, `heatmap`, `discoveries`, `recap`).
- `ui/screen/profile/ProfileViewModel.kt` - inputs add `ListeningInsightsStore`; `loadSnapshot`
  computes favorites+discovery dates, achievements, heatmap, discoveries and recap on IO; period
  top lists enrich their first-play dates; remove/move favorite-line operations update state.
- `ui/screen/profile/ProfileScreen.kt` - renders the Year in music card/story, rotating lyric
  card, achievements, heatmap and discoveries; `Since` labels in favorites/ranked rows; overflow
  **Share profile card**; overlays pause lyric rotation.
- `MainModule.kt` - registers `ListeningInsightsStore` and passes it to `ProfileViewModel`.
- `res/values/strings.xml` - profile insight strings (recap, achievements, heatmap, discoveries,
  favorite-line management, profile card) next to the existing profile block.

### docs/MISSING_FEATURES.md

No change: no profile-insight gap is listed there.

### AGENTS.md (Repository Code Map)

- `core/model/` - `profile/` also lists `ProfileAchievement`, `AchievementMetrics`,
  `AchievementStatus`, `AchievementCatalog`.
- `data/model/` - add `FavoriteLyricLine`.
- `data/local/` - `profile/` adds `ListeningInsightsStore`; `UserProfileStore` owns up to five
  pinned lyric lines in `profile/favorite_lyrics.json` and mirrors the first into the Room column.
- `data/local/room/` - `PlayEventDao` adds discovery/heatmap/year insight queries.
- `ui/component/compose/sharecard/` - add `ProfileShareCard` (4:5 profile card + 9:16 recap page
  drawing).
- `ui/screen/profile/` - add `ProfileCommonUi`, `ProfileFavoriteLyricCarousel`,
  `ProfileInsightsSections`, `ProfileRecapStory`, `ProfileShareCardSheet`; update the profile
  screen note to the recap/achievements/heatmap/discoveries/share-card layout and the
  `ProfileSection` note to all seven sections implemented.
- `util/backup/` - `UserProfileBackupEntry` carries `favoriteLyrics`.

### docs/agents/domain.md

No change: no new ADR (ADR-077 still owns the local profile; no Room schema change in run 8).

### docs/architecture/ADR-*.md

No new ADR. No Room schema change (v11 unchanged). Storage uses the existing play tables plus
`files/profile/favorite_lyrics.json` and typed preferences.

## Decisions

- The three reserved section ids are now implemented and therefore visible by default in the
  existing profile-hub order; users who hid a section keep it hidden.
- Year listening time joins each play event with the aggregate song duration (no new column);
  hours/plays/artists all use the same event window.
- Year achievements use year-scoped metrics; the pinned lyric has no timestamp, so an existing
  pinned line counts for the year as well.
- Discovery dates come from the first recorded `PlayEventEntity` row per artist/song; items with
  no events show no `Since` label.
- Favorite line storage keeps the Room column as the first line and the remaining four in
  `favorite_lyrics.json`; backups prefer the full list and fall back to the older single columns.
- Lyric rotation stops on pause, on overlays (story/share/edit) and with system animator scale 0;
  the story has no auto-advance, only tap/progress navigation.
- The story and profile card PNGs use the shared `ShareCardRenderer`/`ShareCardStore` cache and
  FileProvider path; gallery save is offered on API 29+ like the lyric card.
- No new preference keys or switches were added; all insight behaviour is automatic.

## Verification

- Compile gate: `:app:compileGithubDebugKotlin` green after the final edits.
- No lint/assemble/emulator run by this worker; device acceptance (seeded values, paused history,
  rotation pause, heatmap, PNG share) remains for QA.
- SQL cross-checks used by the UI: `COUNT(*)`/`SUM(duration)` over the year event range, distinct
  song/artist counts, `MIN(played_at)` per artist/song, and `strftime('%w'/'%H', 'localtime')`
  grouped counts for the heatmap.
