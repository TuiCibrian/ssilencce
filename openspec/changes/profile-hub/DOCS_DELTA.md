# profile-hub — docs delta

## Change

Profile entry points and customization on top of the run 7b local profile:

- Settings root card (`ProfileCardPreference` + Compose `ProfileSettingsCard`), 64 dp
  avatar/monogram, name, `"<hours> h listened · <n>-day streak"`, View profile + chevron; the
  no-identity state says "Create your profile" and opens the profile edit sheet.
- Aurora drawer header replaced with a 52 dp avatar + name + "View profile" row; it stays outside
  drawer edit groups and opens the profile.
- Profile screen: the 56 dp glass pencil circle (`AuroraDesign.floatingCircleSize`) is the only
  edit entry; the toolbar overflow opens the new **Customize profile** screen.
- Customize profile: persisted section order/visibility (Stats, Favorite lyric, Favorites and Top
  lists are implemented; `year_in_music`, `achievements` and `when_you_listen` are declared and
  hidden until later updates), default-off header tint from the all-time top song cover
  (`PaletteProcessor` background clamped like `PlayerBackgroundColor`), default-off pause
  listening history (gates `RealSmartRepository` play-count/play-event/history/skip writers;
  playback, scrobbling and resume positions unaffected), and a confirmed clear-statistics action
  (play counts, play events and history only, in one Room transaction).
- New preferences: `profile_sections`, `profile_header_tint`, `profile_pause_listening_history`.
  Defaults preserve the previous look/behavior. No Room schema change, no permissions.

## Doc updates

### docs/FEATURES.md

Add under **10. Metadata & Info**, immediately after the existing **Local profile** bullet:

- **Profile hub** - The local profile is also reachable from a card at the top of Settings (64 dp
  avatar or monogram, name, one-line "H h listened · N-day streak", View profile chevron; before
  an identity exists the card says "Create your profile" and opens the edit sheet) and from the
  Aurora drawer header (52 dp avatar, name, View profile; the header is not a removable/reorderable
  drawer entry). The Home avatar still opens the profile. On the profile screen a 56 dp glass
  pencil circle (`AuroraDesign.floatingCircleSize`) is the single edit entry, and the toolbar
  overflow opens **Customize profile**, which persists section order/visibility (Stats, Favorite
  lyric, Favorites and Top lists now; Year in music, Achievements and When you listen are reserved
  ids hidden until implemented), a default-off **Header color from your top song** switch (cover
  palette clamped by `PlayerBackgroundColor`), a default-off **Pause listening history** switch
  (play counts, play events, history and skip statistics stop being recorded; playback, scrobbling
  and saved resume positions are unaffected; the hint follows the state) and a confirmed **Clear
  statistics…** action that deletes play counts, play events and history only, keeps playlists,
  queues, favorites and the profile, and invalidates the play-statistics snapshot cache. All state
  lives in preferences/existing tables; no schema bump, polling or background work.

### docs/CODE_MAP.md

Add new entries (using the existing Purpose / Responsibilities / Inputs / Outputs / Dependencies /
Consumed by / Related files / Notes format):

- `core/model/profile/ProfileSections.kt` - Profile section catalog and persisted order/visibility.
  - **Purpose:** Declare the configurable profile sections and keep their order/visibility in one
    pure model.
  - **Responsibilities:** Stable ids (`stats`, `year_in_music`, `favorite_lyric`, `favorites`,
    `achievements`, `top_lists`, `when_you_listen`), implemented flags, `visibleSections`,
    `customizableSections`, `withVisible`, `movedTo`, preference serialization/parsing that appends
    unknown/new ids and does not persist reserved ids.
  - **Inputs:** Stored preference string; id/target id; visibility flag.
  - **Outputs:** Ordered implemented section list and a serialized order/hidden string.
  - **Dependencies:** `R.string` titles, Compose `@Immutable`.
  - **Consumed by:** `Preferences`, `ProfileViewModel`, `ProfileScreen`,
    `ProfileCustomizeScreen`.
  - **Related files:** `util/Preferences.kt`, `ui/screen/profile/ProfileModels.kt`.
  - **Notes:** Android-free; reserved ids stay hidden by default until a later update implements
    them.

- `data/local/profile/ListeningStatisticsStore.kt` - Destructive listening-statistics reset.
  - **Purpose:** Clear only the statistics tables from the profile customize screen.
  - **Responsibilities:** One `database.withTransaction` deleting `PlayCountEntity`,
    `PlayEventEntity` and `HistoryEntity` rows.
  - **Inputs:** `SsilencceDatabase`.
  - **Outputs:** Cleared statistics tables; other data untouched.
  - **Dependencies:** Room `withTransaction`, the three DAOs.
  - **Consumed by:** `ProfileCustomizeViewModel`.
  - **Related files:** `PlayCountDao.kt`, `PlayEventDao.kt`, `HistoryDao.kt`, `MainModule.kt`.
  - **Notes:** Never deletes playlists, named queues, favorites, the profile row/avatar, resume
    positions or playback parameters.

- `ui/component/compose/profile/ProfileSettingsCard.kt` - Settings-root profile card.
  - **Purpose:** Show the local identity and listening totals as the first Settings row.
  - **Responsibilities:** 64 dp avatar/monogram, name or "Create your profile", hours/streak line,
    View profile + chevron, Aurora glass/Material fallback, click callback with the no-profile flag.
  - **Inputs:** `ProfileHeaderSummary`, click callback, modifier.
  - **Outputs:** Compose card.
  - **Dependencies:** `ProfileAvatar`, `ProfileHeaderSummary`, `AuroraDesign`.
  - **Consumed by:** `ProfileCardPreference`.
  - **Related files:** `ui/component/preferences/ProfileCardPreference.kt`,
    `res/layout/preference_profile_card.xml`.
  - **Notes:** The summary is formatted with the locale number format; no database work here.

- `ui/component/preferences/ProfileCardPreference.kt` - Settings-root profile preference host.
  - **Purpose:** Host the Compose profile card as the first preference of the Settings root.
  - **Responsibilities:** Bind a `ComposeView` from `preference_profile_card.xml`, apply
    `SsilencceTheme`, collect the fragment-supplied `ProfileHeaderViewModel`, forward the click and
    flag.
  - **Inputs:** Context/attrs; `ProfileHeaderViewModel`; `onOpenProfile(Boolean)`.
  - **Outputs:** Compose card in the preference row.
  - **Dependencies:** AndroidX Preference, Compose `ComposeView`, `ProfileSettingsCard`.
  - **Consumed by:** `res/xml/preferences.xml`, `PreferenceScreenFragment`.
  - **Related files:** `ProfileSettingsCard.kt`, `ProfileHeaderViewModel.kt`.
  - **Notes:** The fragment wires the model/callback in `preparePreferences`; the card has its own
    clickable Compose surface.

- `ui/screen/profile/ProfileHeaderViewModel.kt` - Lightweight profile summary.
  - **Purpose:** Feed the Settings card and drawer header without loading favorites/top lists.
  - **Responsibilities:** `refresh()` loads the profile, total listening time and current streak on
    IO and exposes `ProfileHeaderSummary`.
  - **Inputs:** `UserProfileStore`, `PlayCountDao`, `PlayEventDao`.
  - **Outputs:** `StateFlow<ProfileHeaderSummary>`.
  - **Dependencies:** `ProfileStatistics.currentStreak`.
  - **Consumed by:** `ProfileCardPreference`, `AbsSlidingMusicPanelActivity`.
  - **Related files:** `ProfileModels.kt`, `ProfileStatistics.kt`.
  - **Notes:** Refreshes only on Settings resume and drawer open; no polling.

- `ui/screen/profile/ProfileCustomizeScreen.kt` - Compose profile customization.
  - **Purpose:** Edit section order/visibility, header tint, history pause and statistics reset.
  - **Responsibilities:** Drag handles + switches for implemented sections with immediate
    preference writes, header-tint and pause switches with supporting text, clear-statistics row
    with a confirmation dialog.
  - **Inputs:** `ProfileCustomizeViewModel`, preference-backed initial state.
  - **Outputs:** Preference writes, statistics-clear requests and toasts.
  - **Dependencies:** `CollapsibleAppBarScaffold`, `ConfirmDialog`, `ProfileSectionState`,
    `AuroraDesign`.
  - **Consumed by:** `ProfileCustomizeFragment`.
  - **Related files:** `ProfileSections.kt`, `ProfileCustomizeViewModel.kt`, `Preferences.kt`.
  - **Notes:** Reserved sections are not listed until implemented; drag reorder commits on release.

- `ui/screen/profile/ProfileCustomizeViewModel.kt` - Customization side effects.
  - **Purpose:** Run the destructive clear-statistics action off the main thread.
  - **Responsibilities:** Call `ListeningStatisticsStore.clear()`, invalidate
    `SongPlayStatisticsCache`, emit success/failure messages and ignore duplicate requests.
  - **Inputs:** `ListeningStatisticsStore`.
  - **Outputs:** Message events; cleared statistics.
  - **Dependencies:** `SongPlayStatisticsCache`.
  - **Consumed by:** `ProfileCustomizeScreen`.
  - **Related files:** `ListeningStatisticsStore.kt`.
  - **Notes:** No state collection or polling.

- `ui/screen/profile/ProfileCustomizeFragment.kt` - Customize destination host.
  - **Purpose:** Host `ProfileCustomizeScreen` on `nav_profile_customize`.
  - **Responsibilities:** ComposeView, shared-axis transition, insets/margins, back handling.
  - **Inputs:** `ProfileCustomizeViewModel`, back dispatcher.
  - **Outputs:** Customize Compose tree.
  - **Dependencies:** `AbsMainActivityFragment`, `SsilencceTheme`.
  - **Consumed by:** `res/navigation/graph_main.xml`.
  - **Related files:** `ProfileCustomizeScreen.kt`.
  - **Notes:** No menu actions.

- `ui/screen/profile/ProfileNavigation.kt` - Profile navigation argument constants.
  - **Purpose:** Share the `open_edit` graph argument name with Settings.
  - **Responsibilities:** `ARG_PROFILE_OPEN_EDIT`.
  - **Inputs:** None.
  - **Outputs:** String constant.
  - **Dependencies:** None.
  - **Consumed by:** `ProfileFragment`, `PreferencesScreenFragment`, `graph_main.xml`.
  - **Related files:** `graph_main.xml`.
  - **Notes:** Defaults to false when absent.

- `res/layout/preference_profile_card.xml` - Custom preference layout.
  - **Purpose:** Host the Compose profile card.
  - **Responsibilities:** Full-width `ComposeView` with `profile_card_compose`.
  - **Inputs:** Preference inflation.
  - **Outputs:** ComposeView row.
  - **Dependencies:** `ProfileCardPreference`.
  - **Consumed by:** `res/xml/preferences.xml`.
  - **Related files:** `ProfileCardPreference.kt`.

Update existing entries:

- `ui/screen/profile/ProfileModels.kt` - add `ProfileHeaderSummary` (profile, total listening
  time, streak, loaded, `hasProfile`) and the `ProfileUiState.sections`/`headerTint` fields.
- `ui/screen/profile/ProfileViewModel.kt` - input list adds `Context`; first load also resolves
  the section list and, when enabled, the clamped top-song cover tint (decoded with
  `CoverProvider` and `PaletteProcessor`); `reload()` is called when the screen is shown so
  returning from customize/edit refreshes preferences and statistics.
- `ui/screen/profile/ProfileScreen.kt` - responsibilities now include the toolbar
  **Customize profile** overflow, the 56 dp pencil circle as the only edit entry, configurable
  section order (stats card, favorite lyric, favorites, period top lists), the header tint
  background and the removed avatar-click/edit-hint duplicates.
- `ui/screen/profile/ProfileFragment.kt` - also navigates to `nav_profile_customize` and passes
  the `open_edit` argument to `ProfileScreen`.
- `ui/component/compose/aurora/AuroraNavigation.kt` - drawer header now renders
  `ProfileAvatar(52.dp)` + name + "View profile" with `combinedClickable` (tap opens the profile,
  long press edits); accepts `ProfileHeaderSummary`/`onProfile`; the app-mark/`Image` header is gone.
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` - holds the activity-scoped
  `ProfileHeaderViewModel`, refreshes it when the drawer opens, and passes the summary/profile
  callback to `AuroraLibraryDrawer`.
- `util/Preferences.kt` - adds `profileSections`, `profileHeaderTint`,
  `pauseListeningHistory` and the three keys.
- `data/local/repository/SmartRepository.kt` - `insetOrIncrementPlayCount`,
  `insetOrIncrementSkipCount` and `upsertSongInHistory` return early when
  `pauseListeningHistory` is on.
- `core/sort/SongPlayStatisticsCache.kt` - adds `invalidate()` used after clearing statistics.
- `ui/screen/settings/PreferencesScreenFragment.kt` - wires the profile card model/callback,
  refreshes it on resume and navigates to the profile with `open_edit` when no identity exists.
- `MainModule.kt` - registers `ListeningStatisticsStore`, `ProfileHeaderViewModel` and
  `ProfileCustomizeViewModel`; passes `androidContext()` to `ProfileViewModel`.
- `res/navigation/graph_main.xml` - `nav_profile` gains the boolean `open_edit` argument
  (default false) and `nav_profile_customize` hosts `ProfileCustomizeFragment`.
- `res/xml/preferences.xml` - the profile card is the first preference.
- `res/values/strings.xml` - the profile hub strings (card, customize, section labels, switches,
  clear dialog/toasts) next to the existing local-profile block.
- `ui/component/compose/profile/ProfileAvatar.kt` - consumed by the new Settings card and drawer
  header.
- `data/local/profile/UserProfileStore.kt` - consumed by `ProfileHeaderViewModel`.
- `ui/screen/MainActivity.kt` - `nav_profile_customize` hides the bottom sheet/navigation like the
  other full-screen profile destinations.

### docs/MISSING_FEATURES.md

No change: no pending profile-hub gap is listed there.

### AGENTS.md (Repository Code Map)

- `core/model/` - add `profile/` (`ProfileSection`, `ProfileSectionState`) to the model list.
- `data/local/` - add `profile/ListeningStatisticsStore` next to `profile/UserProfileStore`.
- `ui/component/compose/` - add `profile/ProfileSettingsCard` next to `profile/ProfileAvatar`.
- `ui/component/preferences/` - add `ProfileCardPreference` (Settings-root profile card host).
- `ui/screen/profile/` - add `ProfileHeaderViewModel`, `ProfileCustomizeScreen`,
  `ProfileCustomizeFragment`, `ProfileCustomizeViewModel`, `ProfileNavigation`; update the profile
  screen note to the pencil/overflow/configurable-sections layout.
- Playback/Repository note: pause listening history gates the play-count/event/history/skip
  writers only.

### docs/agents/domain.md

No change: no new ADR (the feature uses preferences and existing tables; ADR-077 already owns the
local profile).

### docs/architecture/ADR-*.md

No new ADR. No Room schema change.

## Decisions

- Reserved ids `year_in_music`, `achievements` and `when_you_listen` are declared in
  `ProfileSection` but `implemented = false`: they are never rendered and are not offered by the
  customize screen. Their hidden state is not persisted, so a later update can implement them and
  apply its own default visibility; unknown future ids are appended when the preference is read.
- The section order defaults to the brief's order (Stats, Year in music, Favorite lyric, Favorites,
  Achievements, Top lists, When you listen); only implemented sections affect the visible order.
- The pause switch gates `RealSmartRepository` (the single playback writer path for play counts,
  play events, history and skip counts). Scrobbling stays enabled because the brief scopes the
  switch to local recorded statistics; resume positions are untouched.
- Clear statistics clears `PlayCountEntity`, `PlayEventEntity` and `HistoryEntity` in one Room
  transaction and invalidates `SongPlayStatisticsCache`; playlists, named queues, favorites, the
  profile and resume positions are never touched.
- The Settings root is still AndroidX Preferences, so the profile card is a custom `Preference`
  hosting a ComposeView while the card itself is Compose-first.
- The no-profile card keeps the View profile affordance and opens the profile screen with
  `open_edit = true` (the existing edit sheet); the no-profile title is "Create your profile".
- Header tint reuses `PaletteProcessor.getPaletteColor`, whose background is already clamped by
  `PlayerBackgroundColor`; it defaults off and only runs when the screen is shown.

## Verification

- Compile gate: `:app:compileGithubDebugKotlin` green after the final edits.
- No lint/assemble/emulator run by this worker; runtime acceptance remains for QA.
