# Lyrics selection actions

## Why

Long-pressing a lyric line currently opens an A-B repeat sheet only. The selection mode that
exists in the Now Playing lyrics overlay is buried in the overflow menu and exposes just a few
actions through a top bar, so quoting, sharing, editing and repeating lyric lines is slow and
visually inconsistent with the rest of the Aurora UI.

## What Changes

1. Long-pressing a lyric line selects it and immediately opens a selection bottom sheet; tapping
   lines toggles them while selection mode is active. The old long-press A-B sheet is removed.
2. The selection sheet uses the Aurora dark surface and offers a grid of round actions: Favorite
   line, Share as card, Create edit, Copy, Share, Translate, Edit lyrics and Sync, plus a
   "Repeat…" row that opens a second page.
3. The repeat page repeats the selected line range through the existing A-B repeat engine, or
   sets A/B at the first/last selected line and clears an active loop. Plain lyrics show a hint
   and disable the timestamp-dependent options.
4. Selected lines use a soft rounded highlight (white, or the configured accent colour) with a
   fade-in/out instead of the old box.
5. The lyrics top controls move to the top edge of the lyrics area, respecting the status bar in
   fullscreen.
6. The overflow "Select lyrics" entry keeps entering selection mode without preselecting a line.

No Room schema change; only Preferences (existing accent color) are read.
