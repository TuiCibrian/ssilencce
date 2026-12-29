# search-keyboard — Remove the Search keyboard button

## Why

The main Search screen shows a floating "Keyboard" action button that duplicates the system IME.
Search already focuses the field and opens the keyboard when the screen opens, so the extra button
is redundant, overlaps the mini player area and is not part of the Aurora monochrome glass contract.

## What Changes

- Remove the `keyboardPopup` extended FAB from `fragment_search.xml` and every reference in
  `SearchFragment` (click handling, FAB margin observer, keyboard-visibility show/hide, scroll
  shrink/extend).
- Keep the existing `focusAndShowKeyboard()` call on the search field so Search still opens with the
  field focused and the IME visible.
- Remove the now-unused `ic_keyboard_24dp` drawable. Keep the English `keyboard` string key because
  translated copies still exist in the locale files (removing the default key would make lint report
  `ExtraTranslation`).
- No Compose search bar renders a keyboard button; `QuickSearchBar` keeps its search/clear actions.
