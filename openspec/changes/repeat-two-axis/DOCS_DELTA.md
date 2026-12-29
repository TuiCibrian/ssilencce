# DOCS_DELTA — repeat-two-axis

Replace or add the bullets below in the corresponding docs. Do not apply these edits from the
worker worktree.

## docs/FEATURES.md

Replace the first sentence of **Playback modes** (currently: "Repeat (off / all / one, plus an
optional fourth load-next-and-pause state enabled in Playback settings)") with:

- **Playback modes** — Repeat is modelled as two independent choices: **When the song ends** (Play
  next song — default, Stop after this song, Repeat the same song, Load next song and pause) and
  **When the queue ends** (Jump to next queue — default, Just stop there, Repeat the same queue).
  The Repeat options sheet also offers "When the last queue ends, jump to the first queue" (default
  on), "Resume the next queue from its last position" (default on) and "Re-shuffle the queue when it
  repeats (if shuffle is on)" (default off). Stop-after-this-song is a one-shot that pauses at the
  end of the current song and returns to Play next song; Load next song and pause starts every
  automatically loaded song paused at 0. Jump to next queue switches saved queues in selector order,
  keeps playing, wraps per the option (a single saved queue is both last and first and restarts in
  place) and resumes the target at its stored position; a queue that finished restarts from its
  first song on its next visit. The repeat button shows the song-end mode
  with a queue-end badge; tapping it opens the sheet and long-pressing it cycles the song-end mode.
  The old single repeat mode is migrated once to the pair; the options are also available in
  Settings > Playback.

Append to the same **Playback modes** bullet (or as its own bullet): "Repeat-one and repeat-queue
map to Media3 REPEAT_MODE_ONE/ALL; an external repeat change (Android Auto, Cast, the Media3 system
notification) is folded back into the pair. The system notification's repeat action opens the
Repeat options dialog through a direct activity PendingIntent; from the native media card the
repeat button cycles the song-end mode because SystemUI cannot start an activity from a session
custom action. The Classic notification has no repeat action in its fixed layout."

In the **Queue screen** bullet, after "repeat/shuffle" add: "the repeat control opens the Repeat
options sheet and its icon carries the queue-end badge."

## docs/MISSING_FEATURES.md

Section **9. Shuffle & repeat modes**: replace the ssilencce bullet with:

- ssilencce: matches on/off/randomize, per-queue and below-current shuffle behaviors, a visible
  and reorderable shuffled queue, multi-select shuffle actions and repeat load-next-and-pause; the
  two-axis repeat model now also matches the Musicolet song-end and queue-end choices (stop after
  this song, repeat song/queue, jump to the next saved queue with a first-queue wrap and
  resume-from-last-position, and optional reshuffle on queue repeat). The remaining difference is
  the broader smart-shuffle strategy set ssilencce already has.

## docs/CODE_MAP.md

Replace the `playback/RepeatPolicy.kt` entry with:

- `playback/RepeatPolicy.kt` - Pure two-axis repeat policy.
  - **Purpose:** Map the independent song-end and queue-end choices to one Media3 repeat mode and
    the service's transition rules.
  - **Responsibilities:** PlayNext/StopAfterSong/RepeatSong/LoadNextAndPause and
    NextQueue/Stop/RepeatQueue state, `media3RepeatMode` (ONE/ALL/OFF), pause-at-end and
    pause-after-transition decisions, legacy single-mode migration, external Media3 mode folding,
    quick song-end cycling.
  - **Inputs:** Stored song-end/queue-end values, Media3 repeat mode, transition reason.
  - **Outputs:** Media3 repeat mode, pause decisions, migrated state.
  - **Dependencies:** Media3 `Player`.
  - **Consumed by:** `PlaybackService`, `PersistentStorage`, `PlayerViewModel`, settings and
    notification providers.
  - **Related files:** `util/Preferences.kt`, `PlaybackService.kt`, `RepeatOptionsSheet.kt`.

Replace the `ui/screen/player/NamedQueueChainPolicy.kt` entry path with
`playback/NamedQueueChainPolicy.kt`; the responsibilities and related files are unchanged, and its
consumers are now `PlaybackService` (queue-end jump) and `PlayerViewModel` (manual chain).

Add:

- `ui/screen/player/RepeatOptionsSheet.kt` - Compose Repeat options UI.
  - **Purpose:** Two radio groups (song end / queue end) plus the three queue-transition switches,
    and the repeat icon/badge mapping.
  - **Responsibilities:** `RepeatOptionsSheet` (player/queue ModalBottomSheet),
    `RepeatOptionsBottomSheet` (notification dialog-fragment content), `RepeatModeIcon`,
    `repeatIconRes`/`repeatLabelRes` mappings.
  - **Inputs:** `RepeatPolicy.State`, change callbacks.
  - **Consumed by:** `AuroraPlayerScreen`, `QueueScreen`, `RepeatOptionsDialog`.
  - **Related files:** `PlayerViewModel.kt`, `playback/RepeatPolicy.kt`, `strings.xml`.

- `ui/screen/player/RepeatOptionsDialog.kt` - Notification entry point for repeat options.
  - **Purpose:** BottomSheetDialogFragment hosting `RepeatOptionsBottomSheet`.
  - **Responsibilities:** Activity-scoped `PlayerViewModel`, expanded bottom sheet, stable `TAG`.
  - **Inputs:** `MainActivity.ACTION_OPEN_REPEAT_OPTIONS`.
  - **Consumed by:** `MainActivity`.
  - **Notes:** Needed because Android 12+ blocks notification trampolines; notification actions
    target the activity directly.

Update the `PlaybackService.kt` entry: add the queue-end jump to the next saved queue (selector
order, stored resume position, first-queue wrap, self-restart when a single queue is both last and
first, outgoing resume reset), one-shot stop-after-song consumption, shuffle-order rebuild on
queue-repeat wrap, and the two-axis preference application/listener.

Update the `PlayerViewModel.kt` entry: add `repeatSettingsFlow` backed by a shared-preferences
listener, the repeat setter/cycle methods and the manually chained queue policy import after the
`NamedQueueChainPolicy` move.

Update `PersistentStorage.kt`: restore applies `RepeatPolicy.media3RepeatMode`, performs the
one-time marker-guarded initialization/migration from the old `playback_state` REPEAT_MODE and the
legacy load-next flag in the main preferences, then restores the pair.

Update `NamedQueueRepository.kt`: add `resetResume` (finished queue starts from the top next time).

Update `MainActivity.kt`: add `ACTION_OPEN_REPEAT_OPTIONS` and `openRepeatOptions()` (tag-guarded
dialog, state-saved fallback).

Update notification providers: `SsilencceMediaNotificationProvider` adds the repeat action
directly with a MainActivity PendingIntent inside `addNotificationActions` (other buttons keep the
Media3 `ActionFactory`); `CustomLayoutMediaNotificationProvider` builds the repeat action with
that activity PendingIntent directly (app-rendered RemoteViews). Classic has no repeat action.

Update `util/Preferences.kt`: new repeat keys and typed accessors
(`repeat_song_end`, `repeat_queue_end`, `repeat_jump_to_first_queue`, `repeat_resume_next_queue`,
`repeat_reshuffle_on_repeat`), the internal `repeat_settings_initialized` marker and
`initializeRepeatSettings`.

## Decisions

- The new defaults (Play next song + Jump to next queue) apply to installs without a stored legacy
  mode. A one-time initialization marker prevents the new build's own saved Media3 mode from being
  mistaken for legacy state on a later restart. A stored legacy mode migrates as: ALL → RepeatQueue;
  ONE → RepeatSong + Stop; load-next-and-pause active (stored in the main preferences file) →
  LoadNextAndPause + RepeatQueue; OFF → PlayNext + Stop (the previous behavior is preserved for
  upgrading users). If the user already changed a new value before the service initialized the
  pair, those values are kept.
- The pair is global, not per saved queue. Loading a saved queue no longer restores its stored
  Media3 repeat mode (the stored field remains for backup compatibility).
- Jump-to-next-queue only acts when the active saved queue's media IDs exactly match the live
  timeline, matching the existing manual chain policy. The in-progress guard prevents callback
  re-entry. When the resolved target is the active queue itself (a single saved queue is both last
  and first), the wrap option restarts that queue from the beginning and keeps playing; with wrap
  off the queue stays ended. Jump is also skipped while a queue stop position, a sleep-timer stop,
  a running sleep timer or clear-on-completion is active.
- The outgoing saved queue's resume position is reset to the first song after a queue-end jump so
  it can be visited again; incoming queues honor "Resume ... last position" otherwise.
- Notification repeat route: CustomLayout uses a direct activity PendingIntent. Media3 1.10.1's
  native notification (`ActionFactory`) only exposes session-backed intents, so
  `SsilencceMediaNotificationProvider` adds the repeat action with the same activity
  PendingIntent instead of using the `ActionFactory`; no service trampoline is used. Classic's
  fixed layout has no repeat action. The quick long-press/song-end cycle remains for the in-app
  buttons, lock screen, widgets and the legacy player styles; external next/previous behavior is
  unchanged.
- Legacy player styles keep the tap-to-cycle behavior; the sheet is wired to the Aurora player and
  the queue screen (plus the notification dialog route).
- Run-5 native System card: SystemUI sends the native card's repeat custom action to the session,
  and session custom actions cannot open an activity (background activity launch). The configured
  native repeat button therefore uses `Playback.CYCLE_REPEAT` and cycles only the song-end mode,
  which is the accepted behavior; the notification's own repeat action keeps the direct
  `MainActivity.ACTION_OPEN_REPEAT_OPTIONS` activity intent that opens the Repeat options sheet
  (the notification body is the regular app launch). The separate
  `Playback.OPEN_REPEAT_OPTIONS` session command and its `PlaybackService.openRepeatOptions()`
  background-activity-start route were removed because a session custom action cannot start an
  activity. Quick cycle also remains for long-press, widgets, Auto and the in-app buttons.
