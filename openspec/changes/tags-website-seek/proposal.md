# tags-website-seek

## Why

Three Musicolet parity gaps remain in the player UI:

1. Tag values often contain promotional website text (URLs, `www.` frames) that clutters titles, artists, and albums.
2. Dragging the now-playing seek bar cannot be undone; an accidental drag forces a seek.
3. Speed/tempo adjustment is limited to a two-decimal slider, with no exact entry.

## What Changes

- Add a display-only **Hide website info** option with modes Off / Current song only / Everywhere. URL-like values, `www.` tokens, and their bracket frames are removed from title/artist/album text in the UI. Files and tags are never rewritten.
- Add a **cancel target** that appears while dragging the now-playing seek bar. Tapping it restores the pre-drag position. Implemented in the shared `MusicSlider` (all View player styles) plus the Aurora Compose slider.
- Add an **advanced tempo mode** for speed: exact text entry with up to four decimal places plus 0.001x fine-step buttons, applying to the global speed and to per-song overrides. Simple two-decimal mode remains the default.
