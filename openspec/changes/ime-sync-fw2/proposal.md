# ime-sync-fw2 — quick-search pill and mini player move as one block with the keyboard

## Why

Run 9 fix-wave feedback (POCO, 2026-12-09): when a bottom search field gets focus, the mini player
rises first and the pinned search pill rises later, so the pill stays under the keyboard for a
moment and then runs its own animation after the keyboard has settled. Both are anchored to the
same floating chrome stack and must travel with the IME as one block, on open and on close.

Root causes found:

1. The platform dispatches the IME **end state once, before** the keyboard animation starts. Both
   the mini-player peek (`animatePeekHeight`) and the pinned field (`animateBottomMargin`) reacted
   to that single dispatch with their own 260 ms tween. The peek animator started synchronously
   inside the insets callback; the field's tween started later (Compose snapshot collection, a
   `bar.post` hop and the list-padding relayout run first), so the mini player left first.
2. Both tweens use the shell's 260 ms navigation curve, not the IME's own duration/curve, so even
   a simultaneous start could not stay glued to the keyboard and always finished after it.
3. The queue screen animated its Compose pill with `animateDpAsState(260)` from the settled inset,
   a third independent tween.

## What Changes

- New `ImeChromeAnimation`: one `WindowInsetsAnimationCompat.Callback` on the shell root turns the
  system keyboard animation into a per-frame IME height.
- `AbsSlidingMusicPanelActivity` publishes that value (`imeChromeBottomInset`, snapshot state, and
  `addImeChromeFrameListener` for Views), positions the collapsed mini-player peek from it on every
  frame and never tweens the peek for an IME change. The settled inset apply is deferred by one
  animation frame so the pre-animation end-state dispatch cannot place the chrome at the final
  position for a frame.
- View search hosts (`AbsRecyclerViewFragment` for Songs/Albums/Artists/Genres/Years/Playlists/
  Folders, `QuickSearchHost` for album/artist/genre/playlist/year/folder/detail lists) set their
  field margin directly from the same frame value (cancelling any running navigation tween).
  The 260 ms shell motion remains only for keyboard-hidden navigation/More row changes.
- `QueueScreen` pins its Compose pill in the layout phase from the same frame value
  (`Modifier.searchPillChromeOffset`), so the queue list is not recomposed per frame and the pill
  has no second tween. The dialog-hosted legacy queue keeps its own window inset path.
- The mini-player peek formula is now the single chrome stack: `max(navigation row, IME) + mini
  player + search accessory`, which is also where the field sits, so both share one offset.
