# randomize-icon — R2 die glyph for the Randomize shuffle state (run 7b)

## Why

Randomize currently reuses a crossed-arrows-plus-R badge glyph that reads as a shuffle
variant rather than a distinct state, and some system surfaces (notifications, widgets,
Android Auto) still show the plain shuffle-on icon while the player is randomizing. The
user decision board selected a single, recognizable rounded-square die for the Randomize
state so every surface agrees with the in-app player.

## What Changes

- Replace `res/drawable/ic_randomize_24dp.xml` with an R2 stroke-style rounded-square die:
  24 dp viewport, 16 × 16 rounded rect at (4, 4) with radius 4 and five pips.
- Keep the crossed-arrows glyphs for Shuffle off/on; only Randomize uses the die.
- Show the die whenever the active shuffle state is Randomize on:
  - the media notification System (native card / media button preferences) and Custom
    providers,
  - Android Auto media button preferences,
  - the Glance widgets (main, card and full), via the widget playback state,
  - the existing player, Aurora, lock-screen, queue and shuffle-modal surfaces that
    already reference `ic_randomize_24dp`.
- Refresh notification and widget icons when the shuffle state changes between Shuffle
  and Randomize (both keep `shuffleModeEnabled == true`).

## Impact

- `res/drawable/ic_randomize_24dp.xml`
- `playback/notification/SystemMediaButtons.kt`,
  `playback/notification/CustomLayoutMediaNotificationProvider.kt`,
  `playback/notification/SsilencceMediaNotificationProvider.kt`
- `playback/library/AutoMediaButtons.kt`, `playback/PlaybackService.kt`
- `core/appwidgets/state/PlaybackState.kt`, `core/appwidgets/FullWidget.kt`,
  `core/appwidgets/SsilencceGlanceWidget.kt`
- The Classic notification provider has no shuffle action (fixed previous/play/next/
  favorite/close actions), so there is no Randomize surface to update there.
- No Room schema, version, string-resource or behavior-default changes.
