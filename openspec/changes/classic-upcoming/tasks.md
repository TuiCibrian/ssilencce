# Tasks

- [x] Add `SELECT_QUEUE_ITEM` custom command and queue index/media id extras.
- [x] Handle the command in `PlaybackService` (validate item, seek and play) and expose it to the
      app-internal notification controller.
- [x] Add the `notification_classic_up_next` preference (default false) and its settings switch.
- [x] Build the Up next entry list by walking `Timeline.getNextWindowIndex` with the navigation
      repeat policy and shuffle enabled (playlist indices stay queue indices), plus ghost masking.
- [x] Add the Up next container below the Classic transport row in the expanded layout.
- [x] Bind the entries, text colors and click intents in `ClassicMediaNotificationProvider`.
- [x] Cache the list behind a player-event dirty flag so progress refreshes reuse it; metadata
      and queue changes invalidate it even when media ids stay stable.
- [x] Verify the existing Classic background mode (cover/theme/custom) and readable colors.
- [x] Verify shuffle/repeat navigation against `BasePlayer`/`PlaylistTimeline`/`ShuffleOrder`.
- [x] Compile gate green.
