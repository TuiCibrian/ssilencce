# Merge lyrics-select into run 9

## Why

The run-9 `lyrics-select` worker patch (lyrics selection rework) was produced independently of
the compile-green inherited `accent-aurora`, `edit-quality` and `home-profile-bar` changes in
this seeded worktree. The lyrics selection patch and the Aurora accent patch both touch
`LyricsView.kt`, so the two briefs must be merged without regressing either one.

## What Changes

1. Apply `patches/lyrics-select.patch` with 3-way application, resolving the `LyricsView.kt`
   conflict by keeping both the Aurora current-line tint and the new lyric selection state.
2. Keep the accent-derived `MaterialTheme.colorScheme.primary` as the lyric selection color while
   Aurora Glass is active, so the new rounded highlight matches the current lyric line; keep the
   patch's configured-accent/white fallback outside Aurora.
3. Preserve all run-8 lyrics features (favorite line, share as card, create edit, copy/share,
   manual translation precedence, A-B repeat engine) and the inherited accent/edit/home-profile
   work.
4. Preserve the original `openspec/changes/lyrics-select/` records unchanged; the merger records
   only document the integration decision and the doc correction.
