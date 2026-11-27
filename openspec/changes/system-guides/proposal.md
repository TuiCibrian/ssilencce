# Proposal: system guides and navigation customization

## Why

Three small usability gaps remain around system configuration:

- When the playback balance is not centered, playback can sound broken (one channel or one
  earbud quieter) and users have no hint about the cause.
- Background playback depends on battery-optimization, background-activity and system-settings
  access that differ per Android version and OEM. The current battery guide only covers battery
  optimization and auto-start.
- The primary navigation (Aurora ribbon/More/drawer and the legacy bottom tabs) is mostly fixed;
  only the library category list is configurable.

## What Changes

- **Channel-balance warning:** a dismissible warning card in the equalizer sound page and in the
  sound settings sheet while the balance is off-center, plus a one-time Snackbar hint in Now
  Playing that links to the sound settings.
- **Battery/OEM guides:** the battery guide gains a background-activity status (Android 9+
  `ActivityManager.isBackgroundRestricted` and app standby bucket), an Android 11+ guide/intent,
  a platform-aware unrestricted battery flow (direct request when declared, system list on
  Android 15+), and a WRITE_SETTINGS request flow for ringtone/notification/alarm clips.
- **Navigation customization:** new preference-backed customization for the Aurora top bar, the
  Aurora More menu and the three Aurora library drawer groups, plus the legacy library tabs. The
  editor reuses the existing menu-customization dialog pattern (checkbox + up/down arrows) and
  the defaults match the current menus.

No new Android permissions are introduced. Existing preferences and defaults are preserved.
