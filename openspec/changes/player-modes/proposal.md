# player-modes — repeat + shuffle UI (run 7)

## Why

The current repeat/shuffle controls show a single combined two-axis repeat icon and cycle
shuffle modes on tap. The user decision board selected the Musicolet-like model: one repeat
button in Basic mode, two adjacent axis buttons in Advanced mode, an always-open tabbed
repeat modal, a floating shuffle modal, and one consistent "R2 rounded" icon family.

## What Changes

- New R2 icon family: repeat loop (song "1" / queue "Q"), next arrows (song/queue), stop
  glyphs, load-next-and-pause, shuffle off/on and randomize with an R badge.
- Remove the 12 combined `ic_repeat_song_*_queue_*` drawables.
- Player repeat control: one preset button in Basic mode, two axis buttons (song end +
  queue end) in Advanced mode. The last confirmed tab is persisted; when no tab has been
  confirmed the current state decides (Basic if it equals a Basic preset, else Advanced).
- Repeat modal: always opens on tap, with a Basic | Advanced segmented selector. Basic has
  Repeat song / Repeat queue / Don't repeat; Advanced keeps the four song-end rows, three
  queue-end rows and the existing extra switches.
- Shuffle modal: tapping shuffle always opens a centered floating modal with Off / Shuffle /
  Randomize and a "More shuffle modes" row that opens the existing special shuffle UI.
- New `SET_SHUFFLE_STATE` session command so the modal can select a state directly.
- Aurora, legacy player styles, the lock screen and the queue header use the new icons.

## Impact

- `playback/RepeatPolicy.kt`, new `playback/RepeatUiTab.kt`, `util/Preferences.kt`,
  `ui/screen/player/PlayerViewModel.kt`, `playback/Playback.kt`,
  `playback/PlaybackService.kt`.
- `ui/screen/player/RepeatOptionsSheet.kt`, `RepeatOptionsDialog.kt`,
  new `ui/screen/player/ShuffleModeDialog.kt`, `aurora/AuroraPlayerScreen.kt`,
  `aurora/AuroraPlayerFragment.kt`, the seven legacy control fragments and player layouts.
- `ui/screen/lockscreen/LockScreenPlayerScreen.kt` + activity callbacks, `QueueScreen.kt`.
- `res/drawable/ic_*`, `res/values/strings.xml`.
