# Repeat mode as two independent settings

## Why

The player exposes a single repeat cycle (Off → All → One → optional Load-next-and-pause) that
conflates what happens when a song ends with what happens when the queue ends. Musicolet models
these as two independent choices, which lets the user, for example, play the next song but keep
the queue from stopping, or repeat a single song without repeating the queue.

## What Changes

- Replace the single repeat cycle with two settings:
  - **When the song ends**: Play next song (default), Stop after this song, Repeat the same song,
    Load next song and pause.
  - **When the queue ends**: Jump to next queue (default), Just stop there, Repeat the same queue.
- Add three queue-transition options: jump from the last queue to the first (default on), resume
  the next queue from its last position (default on), and re-shuffle a repeated queue when shuffle
  is on (default off).
- Show a compact **Repeat options** bottom sheet (Compose) from the Aurora player repeat button and
  the queue screen. The repeat icon reflects the song-end mode and carries a small badge for the
  queue-end mode. Long-pressing the Aurora repeat button cycles the song-end mode.
- Implement the queue-end behaviors in the playback service: jump to the next saved queue at the
  end of a saved queue (keeping playback), stop at the end of the current song once for the
  one-shot stop mode, and reshuffle when a repeated shuffled queue wraps.
- Map the pair to Media3 repeat modes (ONE / ALL / OFF) and map external Media3 repeat changes
  (notification/custom action) back to the pair.
- Migrate the previously stored Media3 repeat mode into the new pair once.
