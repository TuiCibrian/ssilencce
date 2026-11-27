# Docs delta — system-guides

Apply these bullets/replacements exactly. No ADR is needed: the change adds preferences, Compose UI and
system-intent helpers without changing architecture, persistence or navigation structure.

## `docs/FEATURES.md`

### §2 Equalizer & Sound — add after the "Sound settings sheet" bullet

- **Balance warning** — When the playback balance is not centered, the sound settings sheet and the
  equalizer Sound page show a dismissible warning card with the current skew and a **Recenter balance**
  action. The first time Now Playing opens with an off-center balance, a one-time Snackbar points to the
  sound settings; it is stored so it is never shown again. Dismissing the card hides it for the current
  visit; it returns if the balance is centered and moved off-center again.

### §9 UI, Themes & System — replace the existing "Battery & background guide" bullet with

- **Battery & background guide** (`Settings > Advanced > Battery & background`) — Detects the device OEM
  (Xiaomi/MIUI, Huawei/EMUI, Samsung, OPPO, Realme, Vivo, ASUS, generic Android) and shows tailored
  background-playback steps, the current battery-optimization status, a "pin in recents" tip, and buttons
  for the system battery-optimization, app-details and known OEM auto-start screens. On MIUI it adds the
  launcher-shortcut permission guide. A **Background activity** section reports
  `ActivityManager.isBackgroundRestricted` and the app standby bucket (Android 9+) and opens the per-app
  battery page; its Android 11+ steps explain Unrestricted usage and the Android 15+ "Pause app activity if
  unused" switch. The battery-optimization copy adapts to the platform: the direct exemption dialog is used
  only when the app declares `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, otherwise the system list is opened,
  with an Android 15+ specific note. A **System features** section adds the `WRITE_SETTINGS` special-access
  status/flow used to set clips as ringtones, notifications or alarm sounds, plus a shortcut to the system
  sound settings.

### §9 UI, Themes & System — add after "Entity menu customization"

- **Navigation customization** — Appearance > Navigation menu lets you reorder and hide the Aurora top bar
  entries, the Aurora More menu entries, the three Aurora library-drawer groups (Library, Discover and
  Sound & system) and the legacy bottom tabs. Defaults match the current menus; hidden entries keep their
  saved position; at least one entry per group stays visible, and the legacy tabs keep their five-tab
  limit. Changes apply immediately to the Aurora shell and the legacy bottom bar. The legacy tab editor
  writes the existing Library categories preference, so both settings screens stay in sync.

### §11 Utilities — replace the "Set as ringtone / notification / alarm" bullet with

- **Set as ringtone / notification / alarm** — Built on the trimmer: the clip is published to the matching
  MediaStore audio collection (Android 10+) or the legacy `Ringtones`/`Notifications`/`Alarms` folder
  (Android 8–9) and set through `RingtoneManager`. `WRITE_SETTINGS` is requested through
  `ACTION_MANAGE_WRITE_SETTINGS` (shared `WriteSettingsGuide` helper); the existing default sound is never
  deleted. The same access can be granted from Settings > Advanced > Battery & background > System
  features.

## `docs/MISSING_FEATURES.md`

- §4 Equalizer & sound: delete the bullet
  `- **Channel-balance warning** — headroom handling is implemented; the balance warning is not.`
  (the Surround sound bullet remains).
- §16 Interface & theming: delete the bullet
  `- **Main menu customization** — configurable entries for the primary navigation/drawer (quick access and the song/album/artist/genre/playlist/folder option lists are implemented).`
  and use `No remaining feature gaps.` as the section body.
- §17 OEM support & battery guides: delete the bullet
  `- **Background-playback opt-in** (Android 11+), unrestricted battery access (Android 15+), WRITE_SETTINGS for status bar.`
  and use `No remaining feature gaps.` as the section body.

## `docs/CODE_MAP.md`

### New files

- `core/model/navigation/NavigationCustomization.kt` — Purpose: catalog and persisted state for the primary
  navigation customization. Responsibilities: stable entry keys, ordered/hidden state, default and
  preference parsing, group/page catalog (Aurora ribbon, More menu, drawer Library/Discover/System, legacy
  tabs), library-category key mapping. Inputs: `CategoryInfo.Category`. Outputs:
  `NavigationCustomizationState`/`Item`/`Group`/`Page`. Dependencies: `R`, `CategoryInfo`. Consumed by:
  `Preferences`, `NavigationCustomizationDialog`, `AbsSlidingMusicPanelActivity`, `AuroraNavigation`.
  Related: `MenuCustomizationGroup`.
- `ui/component/preferences/dialog/NavigationCustomizationDialog.kt` — Purpose: Compose editor for the
  navigation groups. Responsibilities: checkbox visibility, up/down reordering, five-tab and
  at-least-one rules, immediate persistence through `Preferences.navigationCustomization`. Consumed by:
  `PreferenceScreenFragment.onDisplayPreferenceDialog`. Related: `MenuCustomizationDialog`.
- `ui/component/compose/BalanceWarningCard.kt` — Purpose: dismissible off-center balance notice.
  Responsibilities: skew percentage/direction copy, Recenter and Dismiss actions. Consumed by:
  `SoundSettingsScreen`, `EqualizerScreen`.
- `util/oem/WriteSettingsGuide.kt` — Purpose: WRITE_SETTINGS special-access flow. Responsibilities:
  status check, `ACTION_MANAGE_WRITE_SETTINGS` intent with package URI, safe fallback to app details, system
  sound settings shortcut. Consumed by: `BatteryGuideFragment`, `AudioCutterScreen`.

### Updated files

- `util/oem/PowerManagementGuide.kt` — add `isBackgroundRestricted`, `appStandbyBucket` + bucket labels,
  `openBackgroundActivitySettings`, the permission-aware battery-exemption flow and guide keys
  (`battery_optimization_note`, `background_playback_*`, `write_settings_access`, `system_sound_settings`).
- `util/Preferences.kt` — add `navigationCustomization`/`setNavigationCustomization` (legacy tabs map to
  `libraryCategories`), `balanceOffCenterHintShown` and its key.
- `core/model/equalizer/SoundState.kt` — add `BalanceState.isCentered` (1% tolerance).
- `ui/component/compose/aurora/AuroraNavigation.kt` — render ribbon/More rows and drawer groups from
  `NavigationCustomizationState`; entries are filtered/ordered and fall back to the full default list.
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — hold the five Aurora customization states, refresh
  them from the preference listener, and pass them to `AuroraNavigation`/`AuroraLibraryDrawer`.
- `ui/component/base/AbsPlayerFragment.kt` — inject `EqualizerManager` and show the one-time balance hint
  Snackbar on `onShow`; its action opens the sound settings.
- `ui/screen/equalizer/EqualizerScreen.kt` — show `BalanceWarningCard` above the EQ content while the
  balance is off-center.
- `ui/screen/sound/SoundSettingsScreen.kt` — show `BalanceWarningCard` inside the volume/balance card.
- `ui/screen/settings/BatteryGuideFragment.kt` — bind the background-activity status/guide/steps and the
  WRITE_SETTINGS/system-sound rows; refresh them in `onResume`.
- `ui/screen/settings/PreferencesScreenFragment.kt` — dispatch the three navigation page keys to
  `NavigationCustomizationDialog`.
- `ui/screen/audiocutter/AudioCutterScreen.kt` — use `WriteSettingsGuide` for the ringtone access check and
  intent.
- `res/xml/preferences_screen_appearance.xml` — add the Navigation menu category (Aurora bar, Aurora
  drawer, legacy tabs).
- `res/xml/preferences_screen_battery.xml` — add the Background activity and System features categories and
  key the optimization note.
- `res/values/strings.xml` — balance, navigation and battery/system-access strings.

## `AGENTS.md`

- Repository Code Map → `core/model/` line: add `navigation/` with “primary navigation customization
  catalog/state (Aurora ribbon, More menu, drawer groups, legacy tabs)”.
- Repository Code Map → `util/oem/` line: add `WriteSettingsGuide` and extend `PowerManagementGuide` with
  “background-activity/standby-bucket status and Android 15-aware battery flow”.
- Repository Code Map → `ui/component/preferences/` line: add `NavigationCustomizationDialog` (“navigation
  order/visibility editor”).
- Repository Code Map → `ui/component/compose/` line: add `BalanceWarningCard` (“off-center balance
  notice”).
- Repository Code Map → `ui/component/compose/aurora/` line: mention configurable ribbon/More/drawer
  entries.
- Repository Code Map → `util/Preferences.kt` line: add navigation customization and the one-time balance
  hint flag.
- Repository Code Map → `ui/screen/settings/` line: mention the background-activity/system-access battery
  guide sections.
- Repository Code Map → `ui/screen/sound/` (inside the player/settings summary): mention the balance
  warning.

## `docs/agents/domain.md`

No change: no ADR was added and the ADR count is unchanged.

## Decisions

- **“Status-bar/ringtone features” interpretation:** the app has no status-bar setting; the only
  WRITE_SETTINGS consumer is the audio-cutter tone assignment. The flow is implemented as a shared
  `WriteSettingsGuide`, surfaced in the battery guide under “System features” and reused by the audio
  cutter. A system sound-settings shortcut was added alongside it.
- **No new permissions:** `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` remains undeclared. The direct
  `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` dialog is used only if the permission is ever declared;
  otherwise the guide opens `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`, with an Android 15+ note that the
  user must pick ssilencce and choose Unrestricted.
- **“Legacy drawer”:** this build has a legacy bottom navigation bar, not a legacy `NavigationView` drawer.
  The legacy tabs editor maps to the existing `library_categories` preference so the old “Library
  categories” dialog and the new navigation editor remain consistent.
- **Drawer library visibility is independent** from the legacy tab visibility: the Aurora drawer still
  shows every available library category by default, matching the previous drawer behavior.
- **Balance warning lifecycle:** the warning card dismissal is per visit (restored when the balance returns
  to center and later moves off-center again); the Now Playing toast/Snackbar is permanent after the first
  display.
