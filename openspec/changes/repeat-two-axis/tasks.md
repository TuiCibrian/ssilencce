# Tasks

- [x] Extend `RepeatPolicy` with the two-axis model (song-end / queue-end), Media3 mapping and
      legacy migration.
- [x] Add preference keys and typed accessors next to the existing repeat preferences.
- [x] Apply the pair in `PlaybackService` and react to preference changes.
- [x] Implement one-shot "Stop after this song" (pause at the end and return to Play next song).
- [x] Implement "Load next song and pause" through the new song-end mode.
- [x] Implement queue-end "Jump to next queue" with stored-position resume, first-queue wrap,
      self-restart when a single saved queue is both last and first, and the in-progress guard.
- [x] Implement "Repeat the same queue" and the optional reshuffle on repeat.
- [x] Map external Media3 repeat mode changes into the pair (notification custom action, widgets).
- [x] Migrate the previously stored repeat mode to the pair.
- [x] Add the Compose Repeat options bottom sheet and the two-axis repeat icon/badge.
- [x] Wire the Aurora player repeat button (tap = sheet, long-press = song-end cycle).
- [x] Wire the queue screen repeat button and overflow entry to the sheet.
- [x] Notification repeat action: app-rendered styles open the Repeat options dialog through a
      direct activity PendingIntent (no notification trampoline); the Media3 native notification
      post-processes its repeat action to the same activity intent because Media3's
      `ActionFactory` only exposes session-backed intents.
- [x] Add the MainActivity `ACTION_OPEN_REPEAT_OPTIONS` route and the `RepeatOptionsDialog`
      fragment; long-press quick cycle and external next/previous behavior stay unchanged.
- [x] Add strings, string arrays and playback settings entries.
- [x] Compile gate passes.
