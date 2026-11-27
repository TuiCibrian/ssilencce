# Proposal: Headset plus (Next/Previous override and per-device filtering)

## Why

The headset mapping added earlier only remaps the single-button gestures. Two common AVRCP gaps
remain: phones/headsets whose dedicated Next/Previous buttons are the only transport keys cannot be
made to seek, and users cannot stop one headset's mapping or auto-resume from applying while another
output device (car, dock, second headset) is active.

## What Changes

- Add an opt-in mode for dedicated MEDIA_NEXT/MEDIA_PREVIOUS keys: skip tracks (current behavior),
  always seek by the configured Rewind/Fast-forward amounts, or seek only when the existing
  fast-forward/rewind long-audio rule allows it (short tracks keep skipping).
- Add an output-device allow-list persisted as opaque device keys/type tokens. It gates both the
  headset button mapping and resume-on-connect. Default: all devices, current behavior.
- Add a Playback → Headphones dialog to choose the filter (enabled switch, wired/USB categories,
  connected Bluetooth devices by name, saved Bluetooth entries) and a settings row.
- Add the Next/Previous mode picker to the existing headset mapping dialog.
- Add only main English strings. No schema, permission, dependency, receiver or service change.

## Impact

- Affected source: `PlaybackService`, `Preferences`, settings XML, `PreferencesScreenFragment`,
  new action enum, output-device filter/catalog, new Compose dialog and the mapping dialog.
- Affected docs: `FEATURES`, `MISSING_FEATURES`, `CODE_MAP`; documented in `DOCS_DELTA.md`.
