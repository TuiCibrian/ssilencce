# DOCS_DELTA — player-modes (run 7)

Apply these changes in a later docs pass. No Room schema change; no ADR required (the only
non-UI addition is the `SET_SHUFFLE_STATE` session command, documented below).

## docs/FEATURES.md

Replace the final part of the **Playback modes** bullet (the sentence starting "Every player
surface (Aurora, all legacy styles…") with:

> Every player surface (Aurora, all legacy styles, Expressive, the queue screen and the lock
> screen player) uses the R2 rounded icon family: a repeat loop with a bold "1" (song) or "Q"
> (queue), next arrows with the same glyphs, stop glyphs, a load-next-and-pause icon and
> shuffle off/on/randomize icons (randomize adds a filled R badge). The player shows one repeat
> button with the selected Basic preset icon, or two adjacent song-end/queue-end buttons in
> Advanced mode; the last confirmed tab is persisted and defaults to Basic when the current
> pair equals a Basic preset, otherwise Advanced. Tapping repeat always opens the tabbed repeat
> modal: **Basic** has Repeat song, Repeat queue and Don't repeat (song RepeatSong; song
> PlayNext + queue RepeatQueue; song PlayNext + queue Stop), while **Advanced** keeps the four
> song-end rows, three queue-end rows and the three queue-transition switches. Selections apply
> immediately and the sheet stays open. The shuffle button always opens a centered floating
> "Shuffle mode" modal with Off (play in order), Shuffle (each song once, random order) and
> Randomize (pick any song every time), plus a More shuffle modes row that opens the existing
> special-shuffle UI; selecting a row applies it and closes the modal. Long-pressing the repeat
> button still cycles the song-end mode.

In the **Queue screen** bullet, replace "shows the combined two-axis state icon" with "shows
the R2 repeat icon for the current pair".

In the **Lock screen player** bullet, replace "the repeat button shows the combined two-axis
state icon and cycles the song-end mode" with "the repeat and shuffle buttons use the R2 icons
and open the same repeat/shuffle modals as the player".

Add a new bullet near the other playback-mode bullets:

> - **Repeat/shuffle icon family (R2 rounded)** — 24 dp vectors shared by the player, lock
>   screen, queue header, widgets and notifications: repeat loop with a bold "1"/"Q", song and
>   queue next arrows, song and queue stop glyphs, load-next-and-pause, shuffle off (two
>   parallel arrows), shuffle on (crossed curves) and randomize (shuffle on plus a filled R
>   badge). The 12 combined two-axis drawables were removed.

## docs/MISSING_FEATURES.md

In Part 2 §9 (Shuffle & repeat modes), replace:

> The repeat controls now also use Musicolet-like combined two-axis state icons and a
> Basic/Advanced preset modal.

with:

> The repeat controls now use the R2 one-button (Basic) / two-button (Advanced) model and a
> tabbed Basic/Advanced modal, and the shuffle button opens a floating Off/Shuffle/Randomize
> modal with a More shuffle modes entry.

Keep the following sentence about the broader smart-shuffle strategy set (it is a ssilencce
extra, not a gap).

## docs/CODE_MAP.md

Add:

- `playback/RepeatUiTab.kt` — Purpose: persisted Basic/Advanced repeat editor tab and Basic
  preset classification. Responsibilities: `RepeatUiTab` (storage value `basic`/`advanced`),
  `RepeatBasicPreset` (RepeatSong/RepeatQueue/Off) and `RepeatPolicy.State.basicPreset()`.
  Inputs: `RepeatPolicy.State`. Outputs: selected tab/preset. Dependencies: `RepeatPolicy`.
  Consumed by: `Preferences`, `PlayerViewModel`, `RepeatOptionsSheet`, player control
  fragments. Related: `RepeatPolicy.kt`, `RepeatOptionsSheet.kt`. Notes: no Room schema change;
  the default tab is computed when no value is stored.
- `ui/screen/player/ShuffleModeDialog.kt` — Purpose: shared floating shuffle chooser (not a
  bottom sheet). Responsibilities: `ShuffleModeDialogFragment` (full-screen transparent
  `DialogFragment` using `Theme.Ssilencce.Dialog.Fullscreen`), centered Compose card with
  Off/Shuffle/Randomize radio rows and a More shuffle modes row that opens
  `ShuffleModeFragment`; direct selection sends `Playback.SET_SHUFFLE_STATE`. Inputs:
  `PlayerViewModel.shuffleModeFlow`/`shuffleStateFlow`. Outputs: session custom command.
  Dependencies: Compose M3, `AuroraDesign`, Koin `activityViewModel`. Consumed by: Aurora
  player, all legacy control fragments, Expressive player and the lock screen. Related:
  `ShuffleModeFragment.kt`, `Playback.SET_SHUFFLE_STATE`.

Update:

- `ui/screen/player/RepeatOptionsSheet.kt` — now hosts the tabbed Basic/Advanced repeat modal
  (segmented selector, three Basic presets, four song-end rows, three queue-end rows, the
  existing queue-transition switches), the R2 icon mapping (`SongEnd`/`QueueEnd`/`State`/
  `RepeatBasicPreset`) and the `RepeatModeIcon` helper. The old combined-icon mapping and the
  four-preset `RepeatPreset` enum are gone.
- `ui/screen/player/PlayerViewModel.kt` — exposes `repeatUiTabFlow`/`repeatUiTab` and
  `setRepeatUiTab`, keeps the tab in sync with repeat preference changes, and adds
  `setShuffleModeState` (direct shuffle selection). No playback-engine logic changed.
- `playback/PlaybackService.kt` — registers and handles `SET_SHUFFLE_STATE` (validates the
  `shuffle_state` extra, applies `setShuffleState`, returns `ERROR_INVALID_STATE` otherwise).
- `playback/Playback.kt` — new `SET_SHUFFLE_STATE` custom command constant.
- `ui/component/base/AbsPlayerControlsFragment.kt` — second `queueRepeatButton` (Advanced
  only), per-axis icons/content descriptions/tints, tab-aware repeat/shuffle state exposure.
- `ui/screen/player/styles/*/…ControlsFragment.kt` — each legacy style exposes the second
  repeat button, tints/animates it and opens `ShuffleModeDialogFragment` from the shuffle
  button.
- `ui/screen/player/styles/expressivestyle/ExpressivePlayerFragment.kt` — second repeat
  button in the action group, tab-aware icon/tint/content description and the shuffle modal.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — one Basic repeat action or two Advanced
  actions, R2 shuffle icon, shuffle tap always opens the modal; `AuroraPlayerFragment.kt`
  hosts `ShuffleModeDialogFragment`.
- `ui/screen/lockscreen/LockScreenPlayerScreen.kt` — R2 repeat/shuffle icons and state
  descriptions; repeat/shuffle taps open the shared modals via new callbacks.
  `LockScreenPlayerActivity.kt` supplies `RepeatOptionsDialog.show` and
  `ShuffleModeDialogFragment.show`.
- `ui/screen/queue/QueueScreen.kt` — passes the persisted tab to `RepeatOptionsSheet` and uses
  the R2 shuffle-on icon when shuffle is active.
- `util/Preferences.kt` — new `REPEAT_UI_TAB` key and `repeatUiTab` property (stored value
  wins; otherwise `RepeatUiTab.defaultFor(repeatState)`).
- `res/values/styles.xml` — new `Theme.Ssilencce.Dialog.Fullscreen` (non-floating, transparent,
  no platform dim; the Compose card draws its own scrim).
- `res/drawable/` — new R2 vectors `ic_song_repeat_24dp`, `ic_queue_repeat_24dp`,
  `ic_song_next_24dp`, `ic_queue_next_24dp`, `ic_song_stop_24dp`, `ic_queue_stop_24dp`,
  `ic_song_load_next_pause_24dp`, `ic_chevron_right_24dp`; rewritten `ic_shuffle_24dp`
  (off), `ic_shuffle_on_24dp`, `ic_randomize_24dp`, `ic_repeat_24dp` (generic loop),
  `ic_repeat_on_24dp` (queue loop), `ic_repeat_one_24dp`/`ic_repeat_one_on_24dp` (song loop)
  and `ic_repeat_pause_24dp` (load-next-pause). Deleted the 12
  `ic_repeat_song_*_queue_*_24dp` drawables.

## docs/agents/domain.md

No change (ADR count unchanged; no ADR added).

## AGENTS.md

In the Repository Code Map `playback/` bullet, add `RepeatUiTab` and the
`SET_SHUFFLE_STATE` session command. In the `ui/screen/player/` bullet, replace the
"two-axis repeat modal" wording with the R2 one/two-button model, the tabbed repeat modal and
the floating `ShuffleModeDialog`. In the `res/` bullet, note the R2 repeat/shuffle vectors.

## Decisions

- Basic "Repeat song" only sets `SongEnd.RepeatSong` and leaves the queue-end choice untouched,
  exactly as the brief maps it; "Repeat queue" and "Don't repeat" write both axes together.
- The Advanced rows follow the brief/board order (song: Stop after this song, Play next song,
  Repeat this song, Load next and pause; queue: Stop, Jump to next queue, Repeat queue) even
  though the persisted enum order is unchanged.
- A stored tab always wins; the computed default (Basic for a Basic preset pair, otherwise
  Advanced) is used only until the user confirms a tab. Changing the repeat pair recomputes the
  default only while no tab is stored.
- Advanced tint semantics: the song-end button is active when `songEnd != PlayNext`; the
  queue-end button is active when `queueEnd == RepeatQueue` (jump-to-next-queue is a transition,
  not a repeat).
- The randomize badge uses a transparent separation gap instead of a literal surface-coloured
  ring: these vectors are tinted at runtime and cannot reference the surface colour. The gap
  reads as the ring on any background and keeps the crossed arrows from touching the badge.
- The shuffle modal always lists Off/Shuffle/Randomize even if the "Standard shuffle" or
  "Randomize shuffle" cycle-inclusion preferences are off; those preferences still govern the
  cycle used by widgets, notifications and the queue toggle.
- The legacy long-press repeat shortcut (cycle song-end) is kept; it does not conflict with
  "tap always opens the modal".
- The lock-screen repeat/shuffle buttons now open the shared dialogs instead of cycling.
