# Docs delta — search-keyboard

Apply these bullets to the project docs. Do not apply them from this worker.

## Decisions

1. **No keyboard button anywhere.** The View-based Search screen was the only place with an explicit
   keyboard action. The shared Compose `QuickSearchBar` (top-level lists, detail song sections, Ghost
   search and queue search) never had one, so no Compose change was needed. Search still focuses the
   field and opens the IME through `focusAndShowKeyboard()`.
2. **The English `keyboard` string key stays.** Its translations still exist in the locale files, so
   deleting the default key would introduce `ExtraTranslation` errors. The key is now unused by the
   UI; it can be pruned together with all translations in a later localization cleanup.
3. **`ic_keyboard_24dp` was removed.** It had no other reference in the app sources.

## `docs/CODE_MAP.md`

Replace the existing `SearchFragment.kt` entry with:

```
- `ui/screen/library/search/SearchFragment.kt` — Search screen with text field, voice input, SearchFilters, grouped results and navigation.
  - **Purpose:** Full-library search UI with filters, modes and voice input.
  - **Responsibilities:** SearchViewModel wiring, SearchAdapter grouped results, mode toggle group, voice search launcher, queue emission, detail navigation.
  - **Inputs:** SearchViewModel flows, optional nav args (FILTER, MODE, QUERY), libraryViewModel playlists.
  - **Outputs:** openSongs via queueFlow, navigation to album/artist/playlist/genre details, refresh().
  - **Dependencies:** AbsMainActivityFragment, SearchAdapter, SearchFilter, SearchQuery.FilterMode.
  - **Consumed by:** NavHost graph (nav_search), launched from Home and all detail fragments.
  - **Related files:** SearchViewModel, LibraryViewModel, SearchAdapter.
  - **Notes:** Debounced results; the field focuses and opens the IME on entry; enter key hides the keyboard. No separate keyboard action button.
```

## `docs/FEATURES.md`

### Section 6 — Search (extend the "Global search" bullet)

- **Global search** — Text field, voice input, 300 ms debounce, grouped results (albums, artists, songs, playlists, genres), and the last 20 submitted queries shown as removable chips (plus Clear history) while the query field is empty. Opening Search focuses the field and shows the keyboard immediately; there is no separate keyboard button.

## `AGENTS.md`

In the "ui/screen/ — Screens" paragraph, the wording already describes `library/ search` generically;
no change needed. No ADR is required (UI affordance removal only).
