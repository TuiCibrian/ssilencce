# DOCS_DELTA — es-qa-fix-r13

Maintained docs are not edited by this worker. Apply these to the maintained docs later.

## docs/CODE_MAP.md

- In the `ui/theme/AuroraHeaderScroll.kt` entry (Responsibilities/Notes), append:
  `applyPinnedHeaderSpace()` now returns whether it changed the pinned top padding while the
  scrolling `RecyclerView` was at the top; in that case `apply()` snaps the list to position 0
  (`scrollToPosition(0)`) and posts one re-apply so a padding change that arrives after the
  first layout does not leave content anchored behind the header (fixes the Playlists shortcut
  header overlap).
- In the `ui/component/compose/container/AuroraRows.kt` entry, note that `AuroraChoiceRow`
  labels wrap up to two lines and optional summaries up to three lines (radio/checkbox rows
  grow only when needed).
- In the `ui/component/compose/aurora/AuroraHomeActions.kt` entry, note the compact home action
  tile metrics (8 dp horizontal padding/gap, 32 dp icon box, 13 sp label) so long labels such
  as `Más reproducidas` wrap at word boundaries at large font scales.
- In the `ui/screen/sleeptimer/SleepTimerScreen.kt` entry, note that the duration quick-preset
  chips use a `FlowRow` of content-sized `OutlinedButton`s (no single-line ellipsis) and
  `SwitchButton` titles wrap up to three lines.
- In the `ui/screen/about/AboutScreen.kt` entry, note that the author-section GitHub/email icon
  buttons use `R.string.view_profile_on_github` / `R.string.write_an_email` for their
  accessibility labels (no hardcoded English).
- In the `ui/component/compose/profile/ProfileSettingsCard.kt` entry, note the summary allows
  two lines.
- In the `ui/screen/profile/ProfileScreen.kt` entry, note that `ProfileStatCell` values allow
  two centered lines with 4 dp cell padding and `FavoriteCard` labels allow two lines.
- In the `ui/screen/edits/ImageEditorScreen.kt` entry, note that the top-bar title allows two
  lines and template labels allow two centered lines.
- In the `res/layout` entry, note that `preference_general_theme.xml` toggle buttons use 13 sp
  text and 4 dp horizontal padding so `Automático` fits in all Spanish locales at 1.3.
- In the `res/values-es` / `res/values` entry, append: `es-qa-fix-r13` rewrites 10 existing
  neutral Spanish values without adding/renaming keys (`backup_ui_customization_summary`,
  `backup_lyrics_translations_summary`, `backup_song_videos_summary`,
  `sleep_timer_stop_only_music_in_foreground_title`, `lock_screen_player_title`,
  `repeat_play_next_song`, `repeat_stop_after_this_song`, `repeat_mode_load_next_pause`,
  `profile_card_create_hint`, `edit_template_minimal`); regional files stay byte-identical,
  and the About accessibility labels reuse existing `view_profile_on_github`/`write_an_email`
  keys (English + regional Spanish).

## docs/FEATURES.md

No changes: no new user-facing feature or setting; these are readability/layout repairs and
neutral Spanish wording fixes for existing surfaces (About accessibility labels, Playlists
header inset, sleep timer, Home cards, theme selector, repeat options, lock screen settings
title, profile card/stats/headers, backup options, edit editor).

## docs/MISSING_FEATURES.md

No changes.

## AGENTS.md / docs/agents/domain.md

No changes. No ADR needed (no architectural decision; existing Aurora header, Compose row,
theme preference and string resources are reused).

## Decisions

- F6 reuses the already-translated existing keys `view_profile_on_github` and `write_an_email`
  instead of adding duplicate About keys. Regional Spanish already translates both; neutral
  `values-es` must only contain keys missing from regional files, and Android resolves the
  regional translations for neutral `es` as verified in QA.
- F12 shortens neutral `lock_screen_player_title` to `Pantalla de bloqueo` rather than adding
  a new key (would fall back to English in other locales) or growing the Settings toolbar;
  page content/summary keep the full "reproductor en pantalla de bloqueo" meaning.
- All shared layout changes are bounded (extra wrapped lines / compact spacing) and keep
  `TextOverflow.Ellipsis` only as a defensive upper bound; measured Spanish strings do not
  reach it at 1.0/1.3 (see FIX_REPORT.md).
- F1–F5 and F16–F20 remain documented legacy regional/BLOCKED exceptions; no regional file is
  modified or overridden by a new neutral key.
- No emulator/device check and no Kotlin flavor compile were run by this worker per brief;
  validation was `validate.py`, ktlint, `git diff --check`, and the shared gate
  `:app:processGithubDebugResources`.
