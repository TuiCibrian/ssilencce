# Docs delta — player-repeat

## docs/FEATURES.md

Section 1, **Playback modes** bullet: replace the sentence

> On the Aurora player and the queue screen the repeat control shows the song-end mode with a queue-end badge; tapping opens the sheet, and long-pressing the Aurora button cycles the song-end mode (legacy player styles keep their tap-to-cycle button).

with

> Every player surface (Aurora, all legacy styles, Expressive, the queue screen and the lock screen player) shows one combined repeat icon: the song-end mode is the main glyph and the queue-end mode is a small corner mark (a "1" loop for repeat song, pause bars for load-next-and-pause, an arrow into a list for jump-to-next-queue, a stop square for stop). Tapping the repeat button opens a repeat modal: **Basic** offers Repeat off (play next song + stop at the queue end), Play through queues (play next song + jump to the next saved queue), Repeat queue and Repeat song as large preset rows mapped onto the two axes; **Advanced** keeps the full song-end/queue-end radio choices and the three queue-transition switches. Selections apply immediately, both sections show the current state, and long-pressing the repeat button cycles the song-end mode without opening the modal.

Section 7, **Queue screen** bullet: replace

> the repeat control opens the Repeat options sheet and its icon carries the queue-end badge

with

> the repeat control opens the repeat modal and shows the combined two-axis state icon

Section 7, **Lock screen player** bullet: after "shuffle/prev/play-pause/next/repeat" add

> (the repeat button shows the combined two-axis state icon and cycles the song-end mode)

## docs/CODE_MAP.md

Replace the `ui/screen/player/RepeatOptionsSheet.kt` entry with:

- `ui/screen/player/RepeatOptionsSheet.kt` - Compose repeat modal and state-icon mapping.
  - **Purpose:** Musicolet-like two-section repeat modal plus the combined two-axis state artwork.
  - **Responsibilities:** `RepeatOptionsSheet` (Aurora player/queue `ModalBottomSheet` with fully expanded state), `RepeatOptionsBottomSheet` (notification dialog-fragment content), **Basic** preset rows (Repeat off / Play through queues / Repeat queue / Repeat song) mapping onto the two axes, **Advanced** song-end and queue-end radio rows plus the three queue-transition switches, `RepeatModeIcon`, `RepeatPolicy.State.repeatIconRes()` and the per-axis `repeatLabelRes()` mappings.
  - **Inputs:** `RepeatPolicy.State`, preset/song-end/queue-end/switch change callbacks.
  - **Outputs:** Repeat state changes and one combined icon resource per state.
  - **Dependencies:** Compose Material3, `RepeatPolicy`, `Preferences.isAuroraAppearance`, `AuroraDesign`.
  - **Consumed by:** `AuroraPlayerScreen`, `QueueScreen`, `RepeatOptionsDialog`.
  - **Related files:** `PlayerViewModel.kt`, `playback/RepeatPolicy.kt`, `strings.xml`, `res/drawable/ic_repeat_song_*_queue_*_24dp.xml`.
  - **Notes:** The 12 combined drawables live in `res/drawable`; the modal is a bottom sheet with Basic/Advanced sections (not Musicolet's simple/advanced tab switch).

Replace the `ui/screen/player/RepeatOptionsDialog.kt` entry with:

- `ui/screen/player/RepeatOptionsDialog.kt` - Shared repeat modal host.
  - **Purpose:** BottomSheetDialogFragment hosting `RepeatOptionsBottomSheet`; opened by every player style and by the notification repeat action.
  - **Responsibilities:** Activity-scoped `PlayerViewModel`, expanded bottom sheet, stable `TAG`, duplicate-guarded `show(FragmentManager)` helper that handles saved state.
  - **Inputs:** `MainActivity.ACTION_OPEN_REPEAT_OPTIONS`, player-style repeat buttons.
  - **Consumed by:** `MainActivity`, `AbsPlayerControlsFragment`, `ExpressivePlayerFragment`.
  - **Dependencies:** ComposeView, `RepeatOptionsBottomSheet`, BottomSheetDialogFragment.
  - **Related files:** `RepeatOptionsSheet.kt`, `AbsPlayerControlsFragment.kt`, `MainActivity.kt`, `playback/notification/*MediaNotificationProvider.kt`.
  - **Notes:** Needed because Android 12+ blocks notification trampolines; notification actions target the activity directly.

Replace the `ui/component/base/AbsPlayerControlsFragment.kt` responsibilities line with:

> Collect progress/duration/play-pause/two-axis repeat/shuffle flows; update the combined repeat icon, content description and tooltip; open the shared repeat modal on repeat tap and cycle the song-end mode on long-press; update MusicSlider and texts, skip-button hold/tap handling, extra-info long-press dialog, preference change handling.

Add to the `ui/screen/player/PlayerViewModel.kt` entry (or update its responsibilities line):

> `repeatSettingsFlow` refreshes for all five repeat preference keys; `setRepeatPreset` writes both repeat ends atomically via `Preferences.setRepeatEnds` for the Basic preset rows.

## docs/MISSING_FEATURES.md

No removal required: the two-axis repeat model was already recorded as matching Musicolet. Optionally extend the ssilencce sentence in Section 9 to note that the repeat controls now also match Musicolet's combined state icons and Basic/Advanced preset presentation.

## AGENTS.md

In the condensed Repository Code Map, `player/` line: replace

> two-axis Repeat options sheet/dialog

with

> two-axis repeat modal (Basic presets + Advanced two-axis choices) and combined state icons

## docs/agents/domain.md

No change: no new ADR, ADR count unchanged.

## ADR

No architectural decision was made. Decision notes only:

- The existing `ModalBottomSheet` / `BottomSheetDialogFragment` container is kept (restyled with the Aurora glass surface when Aurora is on); "modal" here means the new Basic/Advanced content, not a switch to a centered dialog.
- Basic presets are absolute pairs so their meaning is unambiguous. Because the app supports named queues, a fourth preset **Play through queues** (`PlayNext + NextQueue`, the current default) sits next to **Repeat off** (`PlayNext + Stop`). **Repeat song** only changes the song end because the queue end cannot be reached while one song repeats; it keeps the stored queue-end choice.
- The repeat tap-to-cycle behavior of legacy player styles changed to open the modal; long-press now keeps the fast song-end cycle on every player style (previously only Aurora had it). The lock-screen repeat button keeps tap-to-cycle (no modal on the keyguard overlay) and adopts the combined icon.
- Notification icons and the home-screen widget are out of scope per the brief and keep the existing Media3 single-mode artwork.
- No new preference keys and no changed defaults: the stored two-axis state and all existing behaviors stay as they were until the user picks another preset.
