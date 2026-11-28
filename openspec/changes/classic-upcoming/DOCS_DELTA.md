# Documentation delta (classic-upcoming)

## docs/FEATURES.md

Add a new bullet immediately after the `**Notification styles**` bullet:

```markdown
- **Classic Up next list** (`Settings > Playback > Notification > Up next list`, default off) — Adds up to three upcoming songs below the expanded Classic notification controls, one ellipsized `title - artist` line each. The list walks the player's actual timeline, so it follows the active shuffle order; repeat-all wraps around the queue, while repeat-one and repeat-off do not wrap because a manual skip always moves to the following item. Ghost songs are masked as `Hidden track`. Tapping a row jumps to that queue item through the app-internal `SELECT_QUEUE_ITEM` session command, with the media id re-validated so a stale notification cannot play whichever song now sits at that index. The list is rebuilt from player queue/media-item/metadata/repeat/shuffle events and cached across the one-second seek-bar redraws. The switch is enabled only for the Classic style.
```

Append this sentence to the same `**Notification styles**` bullet (after "Backgrounds can follow the app theme, the cover palette or a custom color."):

```markdown
Classic reuses those background modes and derives readable title, subtitle and icon colors from the chosen background luminance.
```

## docs/CODE_MAP.md

Add a new file entry immediately after the `playback/notification/ClassicMediaNotificationProvider.kt` entry:

```markdown
- `playback/notification/ClassicUpNext.kt` — Queue preview rows for the Classic notification.
  - **Purpose:** Resolve the next up to three queue items shown in the expanded Classic notification.
  - **Responsibilities:** Walk `Timeline.getNextWindowIndex` from the current window using the navigation repeat policy (repeat-all wraps; repeat-one is treated as repeat-off, matching manual skips) and `shuffleModeEnabled`, skip blank titles, apply the everywhere website-info filter, mark ghost-folder songs for masking, and expose each row's playlist queue index and media id for the jump command.
  - **Inputs:** Media3 `Player` current timeline/media items (metadata, local configuration tag/URI).
  - **Outputs:** `List<UpNextEntry>`.
  - **Dependencies:** Media3 `Player`/`Timeline`/`MediaItem`, `GhostMode`, `TagWebsiteFilter`.
  - **Consumed by:** `ClassicMediaNotificationProvider`.
  - **Related files:** `ClassicMediaNotificationProvider.kt`, `PlaybackService.kt`.
  - **Notes:** Window indices remain playlist indices; shuffle and repeat are resolved by `Timeline.getNextWindowIndex`/the installed `ShuffleOrder`, the same call behind `Player.getNextMediaItemIndex`. This keeps the preview aligned with `ImprovedShuffleOrder`/`RandomizeShuffleOrder`, including repeat-all wrap.
```

Update the existing `playback/notification/ClassicMediaNotificationProvider.kt` entry:

- **Responsibilities:** add "opt-in expanded Up next list with tappable rows (`SELECT_QUEUE_ITEM`), ghost masking and event-driven refresh".
- **Inputs:** add "`Preferences.notificationClassicUpNext`, player queue/media-item events".
- **Dependencies:** add "`ClassicUpNext.kt`, `Playback.SELECT_QUEUE_ITEM`".
- **Related files:** add "`ClassicUpNext.kt`".
- **Notes:** add "The Up next list is event-driven: timeline, media-item, metadata, repeat and shuffle player events mark it dirty; the 1 Hz seek-bar refresh reuses the cached rows instead of recomputing the queue."

Update the `playback/PlaybackService.kt` notification bullet near line 8183 by appending:

```markdown
It also handles the app-internal `SELECT_QUEUE_ITEM` command from the Classic Up next rows: the queued index is validated against the rendered media id, then the service seeks to that timeline item (shuffle-safe) and starts playback.
```

## docs/MISSING_FEATURES.md

Update the ssilencce paragraph in section 15 (Media notifications) so the Classic description reads:

```markdown
- ssilencce: Classic (default) app-rendered notification with artwork, favorite, seek bar,
  close, previous/play-pause/next and an opt-in tappable three-item Up next list (shuffle and
  repeat aware, ghost-masked, refreshed on queue/media-item events) that is honored on
  Android 13+; plus a custom Media3 notification provider with configurable compact/expanded
  buttons (previous, next, play/pause, favorite, FF, RW, close, shuffle, repeat), a favorite
  toggle, Close/Add-to-playlist replacement and an optional lock-screen artwork broadcast;
  opt-in Small / Big simple / Big with upcoming songs RemoteViews styles add a seek bar,
  always-expanded and theme / cover-palette / custom notification backgrounds, and still
  depend on the platform honoring custom media RemoteViews (Android 13+ may show system media
  controls for them). The system media style cannot render an upcoming list or a custom
  background.
```

No removal is needed elsewhere: the remaining gap for the system style still exists.

## AGENTS.md

In the condensed Repository Code Map, replace the `playback/notification/` bullet with:

```markdown
- `playback/notification/` — Classic app-rendered provider (default, plain custom-view, Android 13+ safe), system Media3 provider (configurable buttons, ghost masking) and opt-in RemoteViews Small/Big styles; Classic additionally offers an opt-in expanded Up next list (three tappable queue previews, shuffle/repeat aware, ghost-masked, event-driven refresh). Lock-screen artwork policy.
```

## docs/agents/domain.md

No changes: no new ADR, no new documentation area.

## ADR

No ADR required: the change reuses the existing notification provider/RemoteViews architecture and the existing custom-command channel; it adds no stack, layering, persistence or packaging decision.

## Decisions

- **Already implemented:** the Classic background mode (cover-derived / theme / custom color) with luminance-based readable title, subtitle and icon colors already existed via `Preferences.notificationBackgroundMode` / `notificationCustomBackgroundColor`, `NotificationBackgroundColorDialog`, and `ClassicColors.fromBackground`. It was verified and not duplicated.
- **Repeat-one:** the preview lists the following queue items without wrapping, matching the existing Big-with-upcoming-songs provider and the fact that a manual skip moves forward while repeat-one keeps replaying the current item.
- **Ghost masking:** when the current item is a ghost song the whole Up next section is hidden (same as the Big advanced provider); individual ghost songs in the preview are shown as `Hidden track` with no artist so they stay tappable without leaking metadata. `GHOST_FOLDERS` changes now also refresh the media notification (previously only widgets), so masking updates immediately when folders are added or removed.
- **Shuffle verification:** window indices are playlist indices, not playback positions (`BasePlayer.getMediaItemAt` resolves `Timeline.getWindow`). Shuffle order is applied by walking `Timeline.getNextWindowIndex(index, navigationRepeatMode, shuffleModeEnabled)`, which uses the `ShuffleOrder` installed by `PlaybackService` (`ImprovedShuffleOrder`/`RandomizeShuffleOrder`) and is the same path used by `Player.getNextMediaItemIndex` and the crossfade preload. Navigation uses the `getRepeatModeForNavigation` policy: repeat-all wraps, repeat-one behaves like repeat-off.
- **Refresh model:** a `Player.Listener` marks the cached list dirty only on timeline, media-item transition, media metadata, repeat-mode and shuffle-mode events. The 1 Hz Classic seek-bar redraw reuses the cached rows, so no queue fingerprint is computed on progress ticks. The ghost-folder filtering flag is compared once per creation (O(1)) to refresh masking if the folder settings change.
- **Session command:** `Playback.SELECT_QUEUE_ITEM` is app-internal (`APP_INTERNAL_COMMANDS`), carries the queue index plus the media id, resolves a stale index by media id, then seeks and plays. Tapping a row starts playback, like tapping a queue row.
- **Scope:** the switch is only enabled for Classic; other styles keep their current behavior, and the default remains off.
