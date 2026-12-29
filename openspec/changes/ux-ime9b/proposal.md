# ux-ime9b — shared floating-chrome spacing and non-search IME safety

## Why

Run 9 reported that the last row of many screens stayed under the floating bottom chrome
(mini player, bottom search field, navigation/More row, system navigation bar), and that
non-search text fields in dialogs and editors could be covered by the keyboard. Spacing was
hard-coded per screen and the View inset helper applied insets only once, so later IME changes
were ignored.

## What Changes

- One shared bottom-padding rule for content behind the shell chrome:
  `FloatingChromePadding` (Views) and `floatingChromeBottomPadding()` / `modalBottomPadding()`
  (Compose). It reads the existing synchronous navigation height and animated mini-player
  margin, adds the navigation-bar inset, any bottom search field that is not already carried by
  the mini player, and 16 dp, and disables `clipToPadding` on View lists.
- Applied to the View library lists/grids/details, Home, Search, Settings preference screens,
  Play info, and to Compose screens using the shared collapsible scaffold, the queue screens,
  Profile, Ghost settings, Customize UI, Song notes, Lyrics editor, Batch tag editor, plus the
  long dialog pickers/sheets in the audit.
- Non-search text fields: Compose editors/sheets use `WindowInsets.ime` (`imePadding` or a
  `max(chrome, ime)` bottom bar); `DialogFragment` windows with text fields resize for the IME;
  the View tag editors now recompute insets and scroll the focused field above the keyboard.
- Search entries, search Back/origin behaviour and the manifest window/IME foundation remain
  owned by parallel worker ux-ime9a and are not changed here.
