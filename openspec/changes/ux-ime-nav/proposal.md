# ux-ime-nav — search origin, Back order, keyboard and floating-chrome spacing

## Why

Run 9's director audit found three app-wide UX defects: text fields were covered by the
keyboard, search opened as a tab so Back landed on Home, and the last row of many lists stayed
under the mini player / navigation / search chrome. Spacing was hard-coded per screen and the
View inset helper applied insets only once.

## What Changes

- **Search origin and Back (ux-ime9a).** Search opens on top of the originating destination
  with its state intact. Back order is IME → clear query → origin; the toolbar arrow closes
  search directly. Transient pickers close after the IME. Covered entries: top-bar Search,
  library bottom pill/quick search, detail quick search, Ghost search + PIN gate, Settings
  search, queue search, Add-to-playlist search, tag-editor MusicBrainz search and lyrics
  search.
- **Shared floating-chrome bottom spacing (ux-ime9b).** One rule for content behind the shell:
  navigation/More row + animated mini player + bottom search field when not carried by the
  mini player + system navigation bar + 16 dp. Views use `FloatingChromePadding`
  (`applyToContent`, `applyToModal`, `clipToPadding = false`); Compose uses
  `floatingChromeBottomPadding()` / `modalBottomPadding()`.
- **Non-search keyboard safety (ux-ime9b).** Compose editors, dialogs and sheets use
  `WindowInsets.ime`; DialogFragment windows with text fields resize; the View tag editors
  recompute insets and scroll the focused field above the IME. `InsetsExt` applies insets
  idempotently so rotation, the More row and IME changes no longer freeze the first pass.
- **Container reconciliation (this merge).** The shared `AuroraModal`, `AuroraSheet` and the
  `AuroraModalDialogFragment` / `AuroraSheetDialogFragment` bridges now follow the same IME
  contract: modals pad and resize for the IME; sheets add IME padding once at the container;
  inner sheet editors no longer duplicate it. Modal/sheet content never adds the shell
  floating-chrome padding, because the shell sits behind the scrim.

No Room, version, preference, string, icon or navigation-graph change is introduced by the
merge. Parent `ux-ime-nav` is complete because both halves are implemented.
