# Tasks

- [x] Remove the `keyboardPopup` extended FAB from `fragment_search.xml`
- [x] Remove its click listener, FAB margin observer and keyboard-visibility show/hide from `SearchFragment`
- [x] Remove the scroll shrink/extend callbacks and their imports
- [x] Keep `focusAndShowKeyboard()` so Search still opens the IME
- [x] Verify no Compose search bar exposes a keyboard button
- [x] Delete the unused `ic_keyboard_24dp` drawable; keep the `keyboard` string key for locale parity
- [x] Compile gate
- [x] Write DOCS_DELTA.md and STATUS
