# es-merge-r13 Report — merge and polish neutral Spanish (`values-es`)

## 1. Result

- `app/src/main/res/values-es/strings.xml`: **one merged file, 2150 resources**
  (2130 strings, 11 plurals, 9 string-arrays), sorted in `values/strings.xml` order with the
  9 arrays from `values/arrays.xml` at the end.
- `app/src/main/res/values-es/strings_part1..4.xml` deleted.
- `values-es-rES` and `values-es-rUS` are byte-identical to the seed:
  - `values-es-rES/strings.xml`: `4b04e449f0606a0b34ed025ce9c7174a7e21644b54a8b69b1e2fd4f5128d9824`
  - `values-es-rUS/strings.xml`: `89bb79b19209522ee90b94c08144ed69e52598d866eaf88ed2cb30d10c7d3bca`
- No other locale, version, dependency, Room schema, test configuration, maintained doc or
  `.opencode`/`.orchestra`/`metadata`/README file touched.
- Fresh keys added to `values-es`: the 4 new `backup-big-videos-r13` strings
  (`backup_song_videos_summary_sized`, `backup_failed_no_space`,
  `backup_saved_too_large_to_share`, `restore_failed_no_space`) and 11 new hardcoded-English
  fix strings (also added to `values/strings.xml`, next to related strings).
- `values/arrays.xml`: added `Spanish (Spain)` (name) + `es-ES` (code) so the in-app picker
  has neutral plus two regional Spanish entries; `values-es` `pref_language_names` gained the
  matching `Español (España)` item (42 names/codes each).

## 2. Validation

Command: `python -X utf8 openspec/changes/es-merge-r13/validate.py`

```
values-es resources: 2150 (strings 2130, plurals 11, arrays 9)
base resources: 3212; covered by values-es + regional: 3065; uncovered justified skips: 147
regional hashes: es-rES 4b04e449...9824; es-rUS 89bb79b1...3bca
RESULT: OK
```

`validate.py` checks: well-formed XML, no duplicate names, tag/type match with base,
placeholder multiset equality, plural `one`/`many`/`other` quantities, array lengths,
no identical-to-English entries, no unescaped apostrophes, no `translatable="false"`,
base resource order, regional hashes and the exact 147-name justified-skip allowlist.

## 3. Native-speaker style and terminology pass

I read the whole merged file in base order (strings, plurals, arrays) and edited 109 entries
before adding the new keys. Basis: run-13 neutral Spanish contract + regional files read as
reference. The two regional files disagree (es-rES formal usted/“fonoteca”/“Configuración”;
es-rUS tú/“playlist”/“carátula”); the contract glossary and neutral tú form won, with the
regional files used where they agree.

Unified terms (also recorded in `DOCS_DELTA.md` Decisions):

| Concept | Unified choice | Replaced / removed |
| --- | --- | --- |
| video | `video` / `videos` (no accent) | 6 `vídeo(s)` forms from part 4 |
| app | `la app` / `apps` in prose and UI | 11 `aplicación` / 4 `aplicaciones` prose forms; Android settings path uses `Aplicaciones` (system menu label) |
| library | `biblioteca` | 1 leftover `fonoteca` (`ghost_search_disabled_message`) |
| Randomize | `Al azar` / `Modo al azar` | `aleatorización` in `reshuffle_queue_randomize`, `randomize_on` |
| Hue | `Tono` | 2 `Matiz` (`accent_color_hue`, `background_color_hue`) |
| Top lists | `Listas principales` / `Tus listas principales` | `Mejores listas` |
| Tap | `Toca` / `Tocar` | 3 `pulsar/pulsa` imperatives (kept `pulsación` for headset key presses) |
| Seek | `desplazamiento`, `barra de progreso`, `retroceder/avanzar` | scrollbar-sounding `barra de desplazamiento`; `desplazar(se)` in headset seek copy |
| Shuffle/Merge/Delete/Remove/Reset | `aleatorio`/`mezclar` (verb), `combinar`, `eliminar`/`borrar`, `quitar`, `restablecer` | consistent with regional and glossary |
| Instagram Stories | kept as product name in sentences; standalone identical entry skipped | `Historias de Instagram` in sentences |

Notable meaning/grammar/wording fixes (selection of 109):

- `notification_style_summary_system`: fixed agreement → “el fondo personalizado y el modo
  siempre expandido están desactivados”.
- `ui_customizer_reset_summary`: wrong meaning “aspecto actual” → “aspecto predeterminado”
  (a reset cannot restore the current custom look).
- `ghost_search_disabled_message`: fonoteca → biblioteca.
- `hide_website_info_summary`: literal “marcos WWW” replaced by real meaning (URLs and web
  domains with or without brackets are removed from displayed text).
- `seek_bar_touch_only_on_thumb_summary`: barra de desplazamiento → barra de progreso;
  `headset_mapping_disclaimer`, `headset_next_previous_mode_summary`,
  `headset_next_previous_seek*`: natural seek wording (`retroceder o avanzar`).
- `lyrics_tap_reaction_title`: ambiguous “al toque” → “al tocar”.
- `lyrics_sync_offset_decrease/increase`: missing preposition → “en 50 ms”;
  `lyrics_sync_offset_hint`: “Los valores positivos adelantan la letra.”
- `shuffle_modes_hint`: “permanece primero” → “se mantiene en primer lugar”.
- `shuffle_behavior_*`: natural “las que siguen a la actual” instead of “debajo”;
  `shuffle_behavior_title` → “Cómo funciona el aleatorio”.
- `repeat_basic_off_summary`: fixed subject shift; `repeat_just_stop_there` → “Solo detenerse”;
  `repeat_reshuffle_on_repeat_*`: consistent `aleatorio`.
- `backup_*`: updated the two changed texts (`backup_song_videos_summary`,
  `backup_successful_with_skipped`) to the new 50 MiB wording from `backup-big-videos-r13`;
  added the 4 new keys in base order; `backup_share_disclosure` “inicios de sesión”.
- `setup_wizard_*`: “en Ajustes”, “al montar almacenamiento”, “Ubicaciones autorizadas”,
  location instead of SAF jargon “árbol”, clearer rescan/folder copy, “información de la app”.
- `queue_*`/`named_queue_*`: “Sin reproducción”, “vacía la cola finalizada”, shorter
  auto-delete title, fixed redundant “límite máximo”.
- `profile_*`: “Tiempo de escucha”, “Hora de mayor escucha”, “Tu año en música”,
  “Nuevos artistas”, “Aún no hay datos de escucha”, “Color del encabezado…”.
- `downloads_*`: “se añaden igualmente” semantic fix, “Explorar la biblioteca”,
  “Términos de servicio”, “Descargar esta versión”, clearer genre/artist locate labels.
- `action_shuffle_play_next`: “añadir” → “reproducir a continuación”; `import_conflict_message`
  natural question; `queue_action_no_next`; `remove_missing_songs_*` “canciones faltantes”;
  `screencast_description` “sin duplicar la pantalla del teléfono”;
  `folder_info_total_songs` “Canciones (incl. subcarpetas)”; `ui_customizer_*`
  “paneles”/“interfaz”; `batch_tag_editor_readable_count` gender agreement and
  `batch_tag_editor_field_kept_changed` clarity.
- `battery_guide_steps_*` arrays and `battery_background_steps`/`battery_guide_shortcuts_summary`
  now agree on `Ajustes → Aplicaciones` and `la app` in prose.
- Grammar checks: no `el/un + feminine noun` mismatches found; no voseo/vosotros/usted
  imperatives; `su/sus` only third-person possessive; opening `¿`/`¡` correct; apostrophes
  escaped; placeholders/plurals unchanged.

## 4. Coverage check — 147 justified skips

`values` (3212 names: 3137 strings/plurals in `strings.xml` + 75 arrays in `arrays.xml`) minus
(`values-es` ∪ `values-es-rES` ∪ `values-es-rUS`) = **147 names**, all justified:

- 8 `translatable="false"` grid size numbers (`grid_size_1`..`grid_size_8`).
- 73 non-array strings: identical in Spanish (technical names, acronyms, product names,
  “Instrumental”, “Experimental”, “Video”, “Instagram Stories”, etc.) or symbol/format/ratio
  only templates (`%1$s: %2$s`, `1:1`, `−100ms`, `mm:ss`, `#RRGGBB`, `%1$d dp`, etc.).
- 66 arrays: 32 `@string`-reference-only entry arrays, 33 `*_values`/technical value arrays,
  1 `pref_language_codes` technical code array.

### 4.1 `translatable="false"` (8)

`grid_size_1`, `grid_size_2`, `grid_size_3`, `grid_size_4`, `grid_size_5`, `grid_size_6`,
`grid_size_7`, `grid_size_8`.

### 4.2 Non-array strings (73)

`ab_repeat_active_range`, `ai_lyrics_preset_groq`, `ai_lyrics_preset_openai`,
`audio_cutter_format_m4a`, `audio_cutter_format_mp3`, `audio_cutter_format_ogg`,
`audio_focus_normal`, `aurora_appearance_title`, `background_color_hex_hint`,
`background_color_swatch`, `batch_tag_editor_field_status`, `batch_tag_editor_skipped_line`,
`crossfade_seconds`, `downloads_duration_minus`, `downloads_duration_plus`,
`downloads_lyrics_instrumental`, `downloads_video_tag`, `edit_export_gif`,
`edit_export_instagram`, `edit_export_video`, `edit_format_portrait`, `edit_format_size`,
`edit_format_square`, `edit_format_story`, `edit_lines_count`, `edit_recent_meta`,
`edit_template_karaoke`, `edit_tool_audio`, `export_format_m3u`, `export_format_m3u8`,
`export_format_pls`, `folder_breadcrumb_separator`, `folder_tree_counts`, `ghost_pin_label`,
`headset_click_delay_value`, `image_crop_aspect_16_9`, `image_crop_aspect_4_5`,
`image_crop_aspect_square`, `lyrics_sync_adjust_earlier`, `lyrics_sync_adjust_later`,
`lyrics_sync_preview_none`, `lyrics_sync_speed_050`, `lyrics_sync_speed_075`,
`lyrics_sync_speed_100`, `notification_upcoming_item`, `oem_asus`, `oem_generic`,
`oem_huawei`, `oem_oppo`, `oem_realme`, `oem_samsung`, `oem_vivo`, `oem_xiaomi`,
`profile_recap_month_label`, `profile_recap_page_of`, `quick_access_tempo_title`,
`repeat_options_summary`, `replay_gain_scan_failure_detail`, `reverb_experimental`,
`screencast_display_resolution`, `screencast_instrumental`, `seek_to_hint`, `song_info_kbps`,
`tags_play_all_source`, `tags_row_description`, `tempo_speed_suffix`,
`tempo_step_decrease_symbol`, `tempo_step_increase_symbol`, `ui_customizer_color_swatch`,
`ui_customizer_dp`, `ui_customizer_group_aurora`, `ui_customizer_percent`,
`ui_customizer_preview_artist`.

Notes: `edit_export_video` (“Video”), `downloads_video_tag` (“Video”) and
`edit_export_instagram` (“Instagram Stories”) became identical to English after unifying on
unaccented `video` and keeping the product name, so they are intentionally skipped rather than
kept as accented or translated variants. `legal` is already in `values-es-rUS` (identical
“Legal”), so it is covered and not in the uncovered set.

### 4.3 @string-reference-only arrays (32)

`pref_album_merge_field_entries`, `pref_album_shuffle_mode_entries`, `pref_appbar_mode_entries`,
`pref_artist_shuffle_mode_entries`, `pref_audio_focus_entries`, `pref_backup_frequency_entries`,
`pref_decoder_mode_entries`, `pref_hide_website_info_entries`, `pref_image_size_entries`,
`pref_lock_screen_wallpaper_entries`, `pref_lyrics_file_format_entries`,
`pref_notification_background_entries`, `pref_notification_style_entries`,
`pref_play_on_startup_entries`, `pref_playlists_cutoff_entries`, `pref_previous_button_entries`,
`pref_queue_same_source_entries`, `pref_recursive_folder_action_entries`,
`pref_repeat_queue_end_entries`, `pref_repeat_song_end_entries`,
`pref_seek_controls_min_duration_entries`, `pref_shuffle_album_song_order_entries`,
`pref_shuffle_artist_song_order_entries`, `pref_shuffle_behavior_entries`,
`pref_shuffle_path_song_order_entries`, `pref_song_title_mode_entries`,
`pref_song_video_display_mode_entries`, `pref_tab_titles_mode_entries`,
`pref_tag_split_separator_entries`, `pref_update_mode_titles`, `queue_next_mode_entries`,
`widget_small_layout_style_entries`.

### 4.4 Value arrays (33)

`pref_album_merge_field_values`, `pref_album_shuffle_mode_values`, `pref_appbar_mode_values`,
`pref_artist_shuffle_mode_values`, `pref_audio_focus_values`, `pref_backup_frequency_values`,
`pref_decoder_mode_values`, `pref_hide_website_info_values`, `pref_image_size_values`,
`pref_lock_screen_wallpaper_values`, `pref_lyrics_file_format_values`,
`pref_notification_background_values`, `pref_notification_style_values`,
`pref_play_on_startup_values`, `pref_playlists_cutoff_values`, `pref_previous_button_values`,
`pref_queue_same_source_values`, `pref_recursive_folder_action_values`,
`pref_repeat_queue_end_values`, `pref_repeat_song_end_values`,
`pref_seek_controls_min_duration_values`, `pref_shuffle_album_song_order_values`,
`pref_shuffle_artist_song_order_values`, `pref_shuffle_behavior_values`,
`pref_shuffle_path_song_order_values`, `pref_song_title_mode_values`,
`pref_song_video_display_mode_values`, `pref_tab_titles_mode_values`,
`pref_tag_split_separator_default_values`, `pref_tag_split_separator_values`,
`pref_update_mode_values`, `queue_next_mode_values`, `widget_small_layout_style_values`.

### 4.5 Language codes (1)

`pref_language_codes`.

## 5. Locale config, language picker and Spanish resolution

- `app/build.gradle.kts:258-260` has `androidResources { generateLocaleConfig = true }` and
  `app/src/main/res/resources.properties` is `unqualifiedResLocale=en-US`.
- With `app/src/main/res/values-es/strings.xml` present, the generated
  `app/build/generated/res/localeConfig/github/debug/xml/_generated_res_locale_config.xml` (and
  the `xml-v35` copy) contains three Spanish locales:
  `<locale android:name="es"/>` (line 11), `<locale android:name="es-ES"/>` (line 12) and
  `<locale android:name="es-US"/>` (line 13), alongside `android:defaultLocale="en-US"`.
  `app/build/intermediates/supported_locale_list/githubDebug/extractGithubDebugSupportedLocales/supported_locales.txt`
  likewise lists `es`, `es-rES`, `es-rUS` (lines 10-12).
- In-app picker: `values/arrays.xml` plus the translated `pref_language_names` in `values-es`
  now expose **three sensible Spanish entries** (42 items each, same order,
  `@string/system_default` preserved):
  - `Spanish` / `es` → **Español** (neutral `values-es` layer)
  - `Spanish (Latin America)` / `es-419` → **Español (Latinoamérica)** (existing regional choice)
  - `Spanish (Spain)` / `es-ES` → **Español (España)** (added `Spanish (Spain)`
    name + `es-ES` code after the existing two entries; maps to `values-es-rES`)
  `values-es-rES`/`values-es-rUS` define no arrays, so es-ES/es-US devices resolve these names
  from `values-es` too.
- Resolution of the new strings:
  - `es-ES`: `values-es-rES` has none of the new keys → Android falls back to `values-es`
    for all 2150 resources not in the regional file (the 10 keys missing from es-rES but
    present in es-rUS are also supplied by `values-es`).
  - `es-US`: `values-es-rUS` wins for its 925 keys; the other 2140 `values-es` keys (all new
    keys) resolve from `values-es`.
  - `es-MX` / other regional Spanish: matches language-only `values-es`, so all 2150
    resources including every new string resolve there.
  - Overlap with regional: `values-es ∩ es-rES = 0`; `values-es ∩ es-rUS = 10` (the 10 old
    es-rUS strings that es-rES lacks). es-rUS keeps precedence because it is more specific.
- Runtime behavior is unchanged apart from added translations; defaults remain English for
  non-Spanish locales.

## 6. Hardcoded English audit (Kotlin/XML)

Scanned all `app/src/**/res` layouts/menus/navigation/preferences XML and all Kotlin source
sets (main, cast, downloads, mlkit, shared, etc.) for literal `android:text/hint/title/summary/
contentDescription/entries/entryValues`, Compose `Text("…")`, `text = "…"`,
`contentDescription = "…"`, `showToast("…")`, dialog titles/messages/buttons, notification
texts, clipboard labels and exception passthroughs.

- XML layouts/menus/navigation/preferences: **no hardcoded English visible text** found (all
  use `@string`/`@array` or non-user-facing `tools:` attributes).
- Seek-control files owned by `np-video-seek-r13` (`VideoHiddenControls.kt`,
  `VideoChromeAutoHide.kt`, `VideoOverlayLyrics.kt`, `SeekCancelPill.kt`,
  `SeekCancelPillOverlay.kt`): **no hardcoded English UI literals** in the seeded revision
  (only `"$title - $artist"`, `"$currentText. $translation"`, `Typeface.create("sans-serif-medium")`);
  no edits made there.

### 6.1 Fixed clear cases (11 new strings in `values/strings.xml` + `values-es/strings.xml`; 11 Kotlin files)

| File:line (post-fix) | Old hardcoded English | New resource |
| --- | --- | --- |
| `extensions/ContextExt.kt:98` | `"No browser installed."` | `no_browser_installed` |
| `extensions/IntentExt.kt:49` | `"Could not share this file."` | `could_not_share_file` |
| `ui/screen/error/ErrorActivity.kt:70` | `"Please, add a description of the problem"` | `crash_report_description` |
| `ui/component/compose/TipView.kt:44` | `"Tip Icon"` | `tip_icon_content_description` |
| `ui/screen/scrobbling/ScrobblingServiceLoginFragment.kt:410,440` | `"User Icon"`, `"Open in browser"` | `scrobbling_user_icon`, `open_in_browser` |
| `ui/screen/equalizer/EqualizerScreen.kt:191,359` | `"File picker not found"` (toasts) | `file_picker_not_found` |
| `ui/screen/equalizer/EqualizerScreen.kt:1936,1942,1994` | `"Edit profile …"`, `"Delete profile …"` (content descriptions) | `equalizer_profile_edit`, `equalizer_profile_delete` |
| `ui/screen/tageditor/SongTagEditorActivity.kt:288` | `"Unknown Album"` (MusicBrainz release fallback shown in picker) | `unknown_album` |
| `core/appwidgets/CardWidget.kt:119,139,151` | `"Previous"`, `"Play/Pause"`, `"Next"` | existing `action_previous`, `action_play_pause`, `action_next` |
| `core/appwidgets/FullWidget.kt:233,270,286,305,322,335` | `"Toggle favorite"`, `"Toggle shuffle mode"`, `"Cycle repeat mode"`, `"Previous"`, `"Play/Pause"`, `"Next"` | new `action_toggle_favorite`, existing `action_toggle_shuffle`, `action_cycle_repeat`, `action_previous`, `action_play_pause`, `action_next` |
| `core/appwidgets/SsilencceGlanceWidget.kt:299,459,845,859,871,897,908,924,935,948,976,987,1003,1014,1034` | same widget control descriptions | same existing/new control resources |
| `core/appwidgets/WidgetComponent.kt:57,69` | `"Album Art"` (content description) | existing `album_art_preview_content_description` |

New base keys added next to related strings: `action_toggle_favorite` (after
`action_toggle_shuffle`), `no_browser_installed` + `file_picker_not_found` (after
`speech_not_supported`), `could_not_share_file` (after `action_share`), `unknown_album` (after
`unknown_year`), `equalizer_profile_edit` + `equalizer_profile_delete` (after
`eq_system_equalizer_unavailable`), `tip_icon_content_description` + `scrobbling_user_icon` +
`open_in_browser` (after `album_art_preview_content_description`), `crash_report_description`
(after `uncaught_error_send`). Spanish texts are in `values-es/strings.xml` at the matching
base offsets.

### 6.2 Listed, deliberately not changed (no refactor / separate scope)

| File:line | Hardcoded English | Why listed only |
| --- | --- | --- |
| `ui/screen/about/AboutScreen.kt:294` | `Text("CI Build")` | About/contributor screen left untouched to respect contributor-info rule (9) |
| `ui/screen/about/AboutScreen.kt:410,420` | `contentDescription = "GitHub profile"`, `"Write an email"` | same |
| `playback/equalizer/EqualizerManager.kt:1436-1468` | Built-in EQ profile names `"Bass Boost"`, `"Classical"`, `"Flat"`, `"Jazz"`, `"Pop"`, `"Rock"`, `"Treble Boost"`, `"Vocal"` (repeated for 5/15/other band counts) | Stored/displayed profile names; localizing needs display-layer mapping, beyond a string swap |
| `ui/screen/download/DownloadsQueue.kt:390-405` | Copied-details labels `"Title:"`, `"Artists:"`, `"Album:"`, `"Album artist:"`, `"Job id:"`, `"Source:"`, `"Stage:"`, `"Error:"`, `"Reason:"`, `"YouTube URL:"`, `"Output path:"`, `"Created at:"`, `"(none)"` | Non-composable diagnostic-string helper; would need context/strings plumbing |
| `ui/screen/settings/PlaybackDiagnosticsDialog.kt:109` | Clipboard label `"Playback diagnostics"` | Not visible UI text (clipboard label only) |
| `data/local/audio/clip/AudioClipExporter.kt:40,66,152,162,193,201,259` and `ui/screen/audiocutter/AudioCutterViewModel.kt:128`; `data/local/audio/clip/RingtoneClipStore.kt:148,170,185,197` | Failure detail strings (`"No audio track"`, `"Could not open the source file"`, `"Could not open the destination file"`, `"Could not create the media entry"`, …) | Surfaced through localized `audio_cutter_export_failed_detail` / `audio_cutter_tone_failed_detail` `%1$s`; dynamic exception detail, mapping would be a refactor |
| `data/local/replaygain/ReplayGainDecoder.kt:57,61,96,113,132,163,183,225,244,247,288`; `ReplayGainScanner.kt:199,309,312`; `ReplayGainTagWriter.kt:90,103,159,171,328,355,397,424,478,…` | `ReplayGainDecodeException` / write failure messages (e.g. `"Couldn't decode …"`, `"File is not writable"`, `"TagLib save failed"`) | Shown as `state.detail` / `%1$s` via `replay_gain_scan_failure_detail` and `replay_gain_scan_error` |
| `data/local/tageditor` / `data/local/MetadataWriter.kt` error messages via `BatchTagEditorViewModel.kt:335,615,818-830` and `BatchTagEditorScreen.kt:939` | Batch tag per-file `detail` (e.g. `"Batch tag plan contains a blank Set value"`) | Displayed in per-file report detail; dynamic exception detail |
| `data/download/DeezerMusicCatalog.kt:313,355-357,382,390-392,736,744,749,760,762,788,801,808,895,960,968`; `SpotifyEmbedParser.kt:81,160-161` | `MusicCatalogException` messages | Currently mapped to generic localized `downloads_*` toast strings in `DownloadsViewModel`; listed for completeness |
| `ui/screen/download/DownloadsQueue.kt:402` (via `reason`), `data/download/*` | `DownloadJob` diagnostic `error`/reason codes | Displayed in copied diagnostic details (see above) |

## 7. Build and gate status

Build hold was released by the coordinator (`BUILD_HELD` removed, `BUILD_RELEASED` present; no
device lease). Ran only the required one-slot gate:

1. `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1 -Tasks ':app:processGithubDebugResources'`
   → `BUILD SUCCESSFUL in 31s`, `[build-gate] exit=0`,
   log `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\es-merge-r13.log`.
2. Inspected generated locale config and supported locale list (three Spanish locales `es`,
   `es-ES`, `es-US` confirmed in section 5).
3. Added the `Spanish (Spain)` / `es-ES` picker entry to `values/arrays.xml` + `values-es`
   (`pref_language_names`) so the picker exposes neutral + two regional Spanish entries; reran
   the same one-slot gate → `BUILD SUCCESSFUL in 22s`, `[build-gate] exit=0` (same log path).
4. Re-ran `python -X utf8 openspec/changes/es-merge-r13/validate.py` → `RESULT: OK`; regional
   files unchanged; no build/lint/assemble/device command was run beyond the required gate.

## 8. Decisions (also in `DOCS_DELTA.md`)

- Chose unaccented `video` (RAE-preferred, neutral, already dominant in parts 2-4) over
  Spain `vídeo`; standalone identical strings `edit_export_video`, `downloads_video_tag`
  and product name `edit_export_instagram` are skipped per the brief's “never identical” rule.
- Chose `app` (feminine) for the application in prose/UI because the brief prioritizes short
  natural labels and the parts already used it predominantly; Android's own menu path uses
  `Aplicaciones`, matching the system label.
- Chose `biblioteca` (neutral; matches es-rUS) over es-rES `fonoteca`; `ajustes` for settings
  (fixed glossary) vs es-rES “Configuración”; `lista de reproducción` (short `lista`) vs
  es-rUS “playlist”/es-rES “lista de reproducción”; `portada` vs es-rUS “carátula”.
- Chose `tú` imperatives and `Toca` for tap (already dominant), removed the few `pulsar/pulsa`
  imperatives while keeping `pulsación` for headset key presses.
- Chose `desplazamiento` for seeking (matches es-rES) and `barra de progreso` for the seek
  bar to avoid the scrollbar meaning of “barra de desplazamiento”.
- Chose three Spanish picker entries: existing “Español” (`es`, neutral) and “Español
  (Latinoamérica)” (`es-419`), plus added “Español (España)” (`es-ES`, maps to
  `values-es-rES`); generated locale config confirms `es`, `es-ES`, `es-US`.
- No Room/version/dependency/test changes; no seek-control edits while np-video-seek-r13 runs
  in parallel. New seek-related English keys from that worker are expected to be reported for
  a focused Spanish follow-up after integration.
