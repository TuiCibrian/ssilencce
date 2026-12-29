# ux-ime9a — Search IME, Back origin and search inventory (first half of ux-ime-nav)

## Why

The run-9 audit found two cross-cutting defects in every search surface:

1. The app is edge-to-edge but only the image editor handled `WindowInsets.ime`, so a
   focused bottom search field was covered by the keyboard and list results could not be
   scrolled above it.
2. Search was opened through the tab navigation path
   (`popUpTo(startDestination) { saveState }`), which discarded the origin. System Back then
   landed on Home instead of the screen where the search started. Inline search also left the
   screen immediately after the IME instead of first clearing the query.

The original ux-ime-nav worker could not start twice. This change is the smaller first half:
search inventory, search IME behaviour and search Back/origin preservation. The remaining
non-search text fields and the shared floating-chrome bottom padding are handed to ux-ime9b.

## What Changes

- **Search navigation:** `nav_search` is pushed on top of the current destination with no
  `popUpTo`. Aurora ribbon/drawer Search, Home search, hold-to-search category and the
  legacy search gesture all keep their origin. A category search requested while Search is
  already open replaces the search screen but keeps the same origin below it.
- **Search Back contract** (shared `SearchBackCallback`): first Back hides the IME, second
  clears the query, third delegates to the origin (navigate up / dismiss the picker). The
  dedicated Search screen implements the same order; its toolbar arrow still closes search
  immediately and returns to the origin.
- **Search IME foundation:** `MainActivity` and the MusicBrainz-capable song tag editor use
  `adjustResize`; `AbsSlidingMusicPanelActivity` publishes synchronous `imeBottomInset` and
  `searchFieldBottomInset` snapshot state; View search hosts and Compose search surfaces use
  it (or `WindowInsets.ime`) to lift only the focused field and add scroll room behind it.
- **Inventory fixes:** top-bar Search, the library bottom pill, detail-screen inline quick
  search, Ghost search (including the PIN gate), settings search, queue search,
  add-to-playlist search, MusicBrainz tag-editor search and the lyrics search dialog.

## Scope and ownership

In scope: the search entries above, the `nav_search` origin path, the small shared IME state
and the search Back callback.

Out of scope (ux-ime9b): the shared floating-chrome bottom-padding helper (mini player +
navigation/More + search pill + FAB + navigation-bar inset + 16 dp) and all remaining
non-search text fields/dialogs. Modal/sheet container migration stays with ui-kit; this
change only sets IME padding/soft-input mode on existing containers.
