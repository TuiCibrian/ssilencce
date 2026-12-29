# Tasks: profile hub

- [x] Add `profile_sections`, `profile_header_tint` and `profile_pause_listening_history` to
      `Preferences` with current-behavior defaults (all sections visible, tint off, pause off).
- [x] Add `core/model/profile/ProfileSections.kt` with the section ids/order state, drag move,
      visibility and forward-compatible preference parsing.
- [x] Add the Settings-root `ProfileCardPreference` + Compose `ProfileSettingsCard`
      (64 dp avatar/monogram, name, hours/streak line, View profile + chevron; create state).
- [x] Replace the Aurora drawer header with the 52 dp avatar + name + View profile row while
      keeping long-press edit mode and the non-removable header.
- [x] Add `ProfileHeaderViewModel` (Settings card + drawer summary, loaded only while shown).
- [x] Move stats into a configurable section and render the profile sections in persisted order.
- [x] Add the 56 dp glass pencil circle as the only edit entry; remove duplicate edit entries.
- [x] Add the profile toolbar overflow -> `nav_profile_customize`.
- [x] Add `ProfileCustomizeScreen` (sections show/hide + drag reorder, header tint switch,
      pause-history switch with state hint, clear-statistics confirmation).
- [x] Add `ListeningStatisticsStore` (single transaction over play counts, play events and
      history), `ProfileCustomizeViewModel`, and `SongPlayStatisticsCache.invalidate()`.
- [x] Gate `RealSmartRepository` play-count, skip-count and history writers on the pause switch.
- [x] Register the new stores/ViewModels in Koin and the new destination/arguments in the nav graph.
- [x] Add English strings next to the existing profile block and the custom layout.
- [x] Run the compile gate repeatedly until green.
- [x] Focused diff review and documentation delta.
