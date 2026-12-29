# Docs delta — notification-lifecycle

Run-5 change: app-visible notification suppression, recents lifecycle, and System (Media3
MediaStyle) as the default notification style.

## Decisions

- **Lock-screen overlay is not "app content".** `AppVisibility` now exposes
  `isAppContentVisible` (started activities minus opted-out overlays) next to the existing
  `isUiVisible`. `LockScreenPlayerActivity` opts out so screen-off playback keeps its foreground
  notification; the sleep-timer foreground-only policy and `ResumeAutoplayPolicy` keep using
  `isUiVisible` and therefore keep their previous behavior.
- **Migration is conservative for run-4 users.** `notification_style_system_migrated` moves the
  style to `system` when there is no stored value, or when the stored value is the old `system`
  default and the run-4 Classic migration never ran. A stored `classic` after that migration is
  preserved because run 4 did not record whether it was an explicit choice.
- **The paused notification is suppressed only after leaving the app while paused.** Pausing from
  the notification while backgrounded still keeps the paused card. Any play intent clears the
  suppression. Paused sessions removed from recents are torn down completely.
- **The System button order is the untouched default only.** It is
  favorite / previous / play-pause / next / close (compact: previous / play-pause / next). Users
  who edited the layout keep their stored arrangement for every style.
- **Close from the notification is unchanged**: pause without fade, persist, remove the
  notification, stop the service; the queue stays loaded.
- `PlaybackService` registers `MediaSessionService.Listener`; a refused foreground promotion
  (Android 12+) falls back to a notification-only update instead of dropping the controls.
- The Custom RemoteViews provider now also suspends late artwork/palette rebuilds on close and
  while app content is visible, matching the Classic provider.

## `docs/FEATURES.md`

Replace, in **Media notification** (currently line 162), the final sentence:

> Defaults for the System and Small/Big styles match the previous notification
> (previous/play-pause/next plus repeat/shuffle). The configurable button arrangement applies to
> the System and Small/Big styles; Classic uses its fixed layout described under Notification
> styles.

with:

> The untouched System default requests the native media-card order favorite, previous,
> play/pause, next, close (compact: previous, play/pause, next); an edited arrangement is honored
> for the System and Small/Big styles, while Classic uses its fixed layout described under
> Notification styles.

Replace the opening of **Notification styles** (currently line 163):

> Classic (default), System media player, Small, Big simple and Big with upcoming songs.

with:

> System media player (default), Classic, Small, Big simple and Big with upcoming songs. The
> System style is the Media3 `MediaStyle` notification backed by the media session token, so
> HyperOS/Android 13+ renders the native media card (art, title/artist, output chip, favorite,
> previous, play/pause, next, close and progress).

Replace the migration sentence in the same bullet:

> A one-time migration moves users of the old default (`system`) to Classic while preserving
> explicit Small/Big choices.

with:

> A one-time migration moves an untouched old default to System (no stored value, or the old
> `system` value when the run-4 Classic migration never ran) while preserving explicit styles,
> including an explicit or run-4-migrated Classic.

Add a new bullet after **Notification styles** (before **Classic Up next list**):

> - **Notification lifecycle** - While any in-app activity is started, the media notification is
>   not posted and the playback service is not promoted to the foreground; returning to the app
>   removes the notification but keeps the started/bound service alive. When the last activity
>   stops while playback is active, the notification is posted and the service is promoted from
>   the activity-stop callback, inside the platform foreground-service start grace period; a
>   refused promotion falls back to a notification-only card through Media3's service listener.
>   Leaving the app while paused leaves no notification. Swiping the app from recents keeps
>   playback and its notification until the user closes it from the notification; closing while
>   paused stops the service and removes everything. The opt-in `Stop when closed from recents`
>   still tears down active playback on task removal.

## `docs/MISSING_FEATURES.md`

In **15. Media notifications**, replace the ssilencce bullet's opening:

> - ssilencce: Classic (default) app-rendered notification with artwork, favorite, seek bar,
>   close, previous/play-pause/next and an opt-in tappable three-item Up next list ...

with:

> - ssilencce: System (default) Media3 MediaStyle notification rendered by Android 13+ as the
>   native media card with favorite, previous, play/pause, next and close, plus a Classic
>   app-rendered notification with artwork, favorite, seek bar, close, previous/play-pause/next
>   and an opt-in tappable three-item Up next list ...

Add to that bullet:

> The notification is hidden while any app content activity is visible and is reposted when the
> last one stops; playback survives a recents swipe until closed from the notification, while a
> paused session is torn down on task removal.

The **11. Notifications** gap text about custom RemoteViews on Android 13+ still applies; keep it.

## `docs/CODE_MAP.md`

Replace the `util/AppVisibility.kt` entry (currently lines 7660-7668) with:

> - `util/AppVisibility.kt` — Process-wide activity visibility tracker.
>   - **Purpose:** Distinguish visible in-app content from a backgrounded app and expose visibility transitions without polling.
>   - **Responsibilities:** Register `ActivityLifecycleCallbacks`, track started activities, per-activity opt-out (`excludeActivity`), volatile `isUiVisible` (any activity) and `isAppContentVisible` (non-opted-out activities), listener callbacks on app-content changes.
>   - **Inputs:** Application registration; `excludeActivity` from keyguard overlays.
>   - **Outputs:** `isUiVisible`, `isAppContentVisible`, visibility-change callbacks.
>   - **Dependencies:** Android lifecycle.
>   - **Consumed by:** `PlaybackService` (notification lifecycle and sleep-timer foreground-only stop), `ResumeAutoplayPolicy`, `LockScreenPlayerActivity`.
>   - **Related files:** `App.kt`, `playback/PlaybackService.kt`.
>   - **Notes:** Callbacks run on Main; flags are readable from any thread. The lock-screen player is excluded from app content so it does not hide the media notification.

Update `core/model/player/NotificationButton.kt` (lines 6405-6413):

- **Responsibilities:** add “default layout, System media-card default layout (`SYSTEM_DEFAULT`: favorite, previous, play/pause, next, close), parse/serialize, slot editing, subset/limit normalization.”
- **Notes:** “Compact is capped at 3 and must be a subset of expanded (max 5). `SYSTEM_DEFAULT` applies only while the user never edited the layout.”

Update `core/model/player/NotificationStyle.kt` (lines 6415-6423):

- **Purpose:** “Describe System (default) / Classic / Small / BigSimple / BigAdvanced presentations and backgrounds.”
- **Notes:** “System is the default and renders through Media3 `MediaStyle`; Classic is app-rendered and Android 13+ may ignore the Small/Big custom layouts.”

Update `playback/notification/SsilencceMediaNotificationProvider.kt` (lines 6956-6964):

- **Purpose:** “Render the untouched native media-card button order or the user-edited actions for the System style.”
- **Inputs:** replace `NotificationButtonLayout` with `Preferences.notificationSystemButtonLayout`.
- **Notes:** “System is the default style; Custom buttons send session commands exposed to in-process controllers.”

Update `playback/notification/CustomLayoutMediaNotificationProvider.kt` (lines 6976-6984):

- **Responsibilities:** append “suspend/resume asynchronous artwork/palette rebuilds while the notification is closed or app content is visible.”
- **Notes:** keep the existing Android 13+ caveat and add “rebuild suspension prevents a late bitmap callback from recreating the notification.”

Update `ui/component/preferences/dialog/NotificationButtonLayoutDialog.kt` (lines 7078-7086):

- **Inputs:** “`NotificationButtonLayout` for the selected style (`notificationButtonLayoutForStyle`).”
- **Notes:** “Compact max 3, expanded max 5; Reset restores the System media-card default for the System style.”

Update the `ClassicMediaNotificationProvider.kt` line 8048 description:

> - `playback/notification/ClassicMediaNotificationProvider.kt` — Classic app-rendered notification style.

(remove “Default”).

Add a new section after the run-2 integration update notes (before the next section):

> #### Run-5 notification lifecycle update notes
>
> - `playback/PlaybackService.kt` — notification visibility follows `AppVisibility.isAppContentVisible`: `onUpdateNotification` removes instead of posting while app content is visible; the last activity stop posts the notification and promotes the service to the foreground; returning to the app removes it; an app left while paused keeps a `pausedNotificationSuppressed` gate until the next play intent. `onTaskRemoved` keeps active playback (promoting the notification) and tears down paused or `stop_when_closed_from_recents` sessions completely, suspending provider rebuilds. Implements `MediaSessionService.Listener` for `ForegroundServiceStartNotAllowedException` with a notification-only fallback. Classic/Custom providers are suspended on close and while app content is visible.
> - `util/AppVisibility.kt` — adds app-content visibility (`isAppContentVisible`), per-activity opt-out and change listeners next to the existing any-activity `isUiVisible`.
> - `playback/notification/...` — System (Media3 MediaStyle) is the default style with the native media-card button order; Classic remains app-rendered; the Custom provider gains rebuild suspension.
> - `core/model/player/NotificationButton.kt`, `NotificationStyle.kt` — `SYSTEM_DEFAULT` layout and the System default.
> - `util/Preferences.kt` — `notificationSystemButtonLayout` / `notificationButtonLayoutForStyle`, System as the fallback style, and `notification_style_system_migrated` moving only untouched defaults.
> - `ui/screen/lockscreen/LockScreenPlayerActivity.kt` — opts out of app-content visibility so screen-off playback keeps its foreground notification.
> - `res/values/arrays.xml`, `res/values/strings.xml`, `res/xml/preferences_screen_playback.xml` — picker order with System first, `app:defaultValue="system"`, updated System summary.

## `docs/agents/domain.md`

- Change `- \`docs/architecture/ADR-*.md\` - 70 ADRs, ADR-001 through ADR-070` to
  `72 ADRs, ADR-001 through ADR-072`.
- Append after the ADR-066 sentence: “ADR-072 makes System the default notification style again
  and defines the app-visibility lifecycle for the media notification and foreground service;
  ADR-066's Classic layout remains available and unchanged.”

## `AGENTS.md`

- In the `playback/` bullet for `PlaybackService.kt`, replace “notifications (Classic, system and
  custom providers)” with “notifications (System default, Classic and custom providers), the
  app-visible notification gate and recents lifecycle”.
- In the `playback/notification/` bullet, replace “Classic app-rendered provider (default, plain
  custom-view, Android 13+ safe), system Media3 provider (configurable buttons, ghost masking)
  and opt-in RemoteViews Small/Big styles” with “System Media3 provider (default native media
  card with favorite/previous/play-pause/next/close, configurable buttons, ghost masking), Classic
  app-rendered provider (plain custom-view, Android 13+ safe) and opt-in Small/Big styles”.
- In the `util/Preferences.kt` bullet, add “System default notification style with untouched-layout
  migration”.

## ADR

Create `docs/architecture/ADR-072-notification-lifecycle-and-system-default.md`:

```markdown
# ADR-072: Notification Lifecycle and System (MediaStyle) Default

## Status

Accepted. Partially supersedes ADR-066: the System media style is the default notification style
again, and the app-visibility lifecycle below governs when any style is posted. Classic remains
available with the layout and close behavior defined by ADR-066.

## Context

The media notification appeared as soon as the app opened, because the restored queue prepared
and the internal MediaController connected. Users expect no media card while they are looking at
the app. They also expect playback to survive swiping the app from recents until they close it
from the notification, and HyperOS/Android 13+ should show the native media card that Musicolet
produces (favorite, previous, play/pause, next, close, progress) instead of the app-drawn Classic
card. The platform also restricts background foreground-service starts on Android 12+.

## Decision

- `AppVisibility` exposes `isAppContentVisible` (started activities minus opted-out overlays) and
  change listeners; `isUiVisible` keeps its any-activity meaning for the sleep timer and
  autoplay policy. The keyguard player activity opts out so screen-off playback keeps its
  foreground notification.
- `PlaybackService.onUpdateNotification` suppresses the notification and foreground promotion
  while app content is visible. The last activity stop posts and promotes from the Media3
  provider inside the platform grace period; returning to the app removes the notification while
  the started/bound service stays alive. A `pausedNotificationSuppressed` gate keeps the
  notification absent after leaving while paused until the next play intent.
- A refused foreground promotion is reported through `MediaSessionService.Listener` and falls
  back to a notification-only update.
- `onTaskRemoved` keeps playing and promotes the notification for active playback; paused
  sessions and the `stop_when_closed_from_recents` opt-in pause all players, remove the
  notification and stop the service. Close from the notification keeps its existing semantics.
- `NotificationStyle.System` is the default (`system` stored value, picker/XML default and
  fallback). Its untouched button layout is `NotificationButtonLayout.SYSTEM_DEFAULT` = favorite,
  previous, play/pause, next, close (compact previous/play/pause/next); an edited layout is
  honored. `notification_style_system_migrated` moves untouched defaults only, preserving
  explicit styles and a stored Classic from the run-4 migration.

## Consequences

- No notification or foreground service while the user is in the app; playback still requires a
  foreground service in the background, started from the activity-stop callback (best effort on
  Android 12+; failures leave a notification-only card).
- The notification is rebuilt when the last activity stops, so the first background frame can
  briefly lack artwork while the provider loads it asynchronously.
- The Classic/Custom providers suspend late artwork rebuilds while the notification must be
  hidden; a stale System-provider bitmap callback is swept once after returning to the app.
- Users who explicitly chose Classic keep it; new installs and untouched old defaults get the
  native card.
- Closing from the notification still pauses, persists and stops the service while keeping the
  queue. Swiping recents while playing keeps the service; swiping while paused removes it.

## Related

- ADR-064 (configurable media notification provider), ADR-065 (custom notification styles),
  ADR-066 (Classic app-rendered notification).
- `openspec/changes/notification-lifecycle/`.
```

## Verification note

Compile gate: `BUILD SUCCESSFUL` (`.orchestra/build-gate.ps1`, app compile task executed). No
lint/assemble/emulator run was performed in this worker; runtime QA of the HyperOS card, the
notification-free in-app playback and the recents behavior remains pending.

## Run-5 fixer update — native System media card (session preferences)

Confirmed failures: with `notification_style=system` and no saved button-layout keys, the
Android 16 native card showed previous / play-pause / next / repeat / shuffle instead of the
untouched System default favorite / previous / play-pause / next / close, and tapping the card's
repeat action cycled `repeat_song_end` instead of opening the Repeat options sheet. Root cause:
`PlaybackService.refreshMediaButtonCustomLayout` always assigned only
`repeatCommand`/`shuffleCommand` to the media notification controller, whose media button
preferences SystemUI uses for the native card on Android 13+.

### `docs/CODE_MAP.md`

Add:

> - `playback/notification/SystemMediaButtons.kt` — System media-card button builder.
>   - **Purpose:** Build the ordered native media-card buttons from the configured System layout
>     for both the Media3 notification actions and the session media button preferences.
>   - **Responsibilities:** Expand/compact selection, close-to-add-to-playlist replacement,
>     favorite/shuffle/repeat icon and title state, seek availability, compact-view extras, and
>     the repeat session action (quick cycle for notification actions, open options for the
>     session/native card).
>   - **Inputs:** `Context`, `NotificationButtonLayout`, available `Player.Commands`, favorite,
>     seek and shuffle state, repeat action.
>   - **Outputs:** `ImmutableList<CommandButton>`.
>   - **Dependencies:** Media3 `CommandButton`, `Preferences`, `Playback`, `RepeatPolicy`.
>   - **Consumed by:** `SsilencceMediaNotificationProvider`, `PlaybackService`.
>   - **Related files:** `notification-lifecycle/DOCS_DELTA.md`, `repeat-two-axis/DOCS_DELTA.md`.

Update the `playback/notification/SsilencceMediaNotificationProvider.kt` entry: its
`getMediaButtons` delegates the ordered button construction to `SystemMediaButtons`; it still
adds the repeat notification action with a direct `MainActivity` activity `PendingIntent` and
keeps the Media3 action for every other button.

Update the `playback/PlaybackService.kt` entry: the connection result and every subsequent
media-button-preference refresh for the media notification controller now use
`Preferences.notificationSystemButtonLayout` through `SystemMediaButtons` (favorite state, close
replacement, availability and compact selection preserved). Android Auto keeps
`AutoMediaButtons`; every repeat route, including the native card, uses `Playback.CYCLE_REPEAT`
and cycles only the song-end mode. SystemUI sends native-card custom actions to the session and a
session custom action cannot start an activity, so the Repeat options sheet is not reachable from
the card; the notification's repeat action keeps the direct
`MainActivity.ACTION_OPEN_REPEAT_OPTIONS` activity `PendingIntent` (the notification body is the
regular app launch).

### `docs/FEATURES.md`

In the **Media notification** bullet, append: “The native media card is driven by the session
media button preferences instead of the provider's notification actions, so the app supplies the
configured System layout, favorite state and repeat/shuffle state; Android SystemUI still decides
the final card placement and presentation. Favorite/close request the secondary-card slots with
the overflow slot as fallback, and when repeat is added to the card its action cycles the
song-end mode (SystemUI cannot open an activity from a session custom action).”

### Decisions / verification limits

- The native card is driven by the session, so only media button preferences (not provider
  notification actions) can make the card show the configured buttons.
- The repeat card action is `Playback.CYCLE_REPEAT` and cycles the song-end mode. The
  notification's repeat action substitutes its direct activity intent for the same marked button
  so the Repeat options sheet remains reachable; the notification body keeps the regular app
  launch, and the session route never opens an activity.
- The shared assemble/lint gate is run by the subdirector; runtime QA is deferred to the silent
  AVD.
