# es-1-r13 report — neutral Spanish part 1

## Output
- `app/src/main/res/values-es/strings_part1.xml` (new file, 307 strings + 9 string-arrays)
- `values-es-rES` and `values-es-rUS` untouched (byte-identical, `git diff` empty).

## Validation
Script: `openspec/changes/es-1-r13/validate.py` (well-formed XML, duplicate names across
strings/arrays, placeholder equality, array lengths, coverage of every name in `missing-00.txt`).

```
target strings: 307
target arrays: 9
translated entries: 316
skipped entries: 73
missing: 0
duplicates: 0
placeholder errors: 0
array length errors: 0
other errors: 0
RESULT: OK
```

## Build gate
`powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1 -Tasks ':app:processGithubDebugResources'`
→ `BUILD SUCCESSFUL`.

## Terminology and decisions
- Reused terms from `values-es-rES` / `values-es-rUS`: cola, lista (de reproducción), aleatorio,
  portada, etiqueta, carpeta, fonoteca (library), almanaque terms, «…» quotes, "Ajustes",
  "Avanzado", "Modo fantasma" per the style contract. Tú form throughout (`Elige`, `Toca`,
  `Mantén pulsada`, `Introduce`).
- "Now Playing": the regional files differ (es-rES "Ahora suena", es-rUS "Reproduciendo ahora"),
  so the contract fixed term **"Reproducción en curso"** was used in
  `notification_use_now_playing_color_*`.
- "Settings > Advanced > Ghost mode": "Ajustes > Avanzado > Modo fantasma".
- "Cover" = portada; "album art" = portada; "Covers" plural feminine ("Portada: %1$d escritas,
  %2$d quitadas, %3$d fallidas").
- "track or disc values" = "valores de pista o disco".
- "per-file overrides" = "valores específicos por archivo".
- "Trim audio" = "Recortar audio"; "clip" kept as "clip"; "audio frame" = "trama de audio".
- "Zoom" label/state translated as "Ampliación" (`Acercar` / `Alejar` for the buttons) to avoid
  untranslated English.
- "media scanner" = "escáner multimedia"; "tag writer" = "escritor de etiquetas".
- Language names inside `pref_language_names` that are identical in Spanish
  (Filipino, Hindi, Tamil) stay as-is inside the translated array to keep its length; the
  `@string/system_default` reference is preserved.
- Battery guide OEM UI labels are translated while keeping product/app names (ssilencce,
  iManager, Mobile Manager) untouched.

## SKIPPED items (73)

### Strings identical in both languages (7)
- `audio_cutter_format_m4a` — "M4A/AAC" identical in both languages (technical format name)
- `audio_cutter_format_mp3` — "MP3" identical in both languages (technical format name)
- `audio_cutter_format_ogg` — "OGG" identical in both languages (technical format name)
- `notification_upcoming_item` — "%1$s - %2$s" identical in both languages (placeholder-only format string)
- `batch_tag_editor_field_status` — "%1$s: %2$s" identical in both languages (placeholder-only format string)
- `batch_tag_editor_skipped_line` — "%1$s - %2$s" identical in both languages (placeholder-only format string)
- `replay_gain_scan_failure_detail` — "%1$s: %2$s" identical in both languages (placeholder-only format string)

### Arrays with only `@string` references (32)
`pref_audio_focus_entries`, `pref_decoder_mode_entries`, `pref_backup_frequency_entries`,
`pref_appbar_mode_entries`, `pref_song_video_display_mode_entries`, `pref_notification_style_entries`,
`pref_notification_background_entries`, `pref_song_title_mode_entries`, `pref_hide_website_info_entries`,
`pref_tab_titles_mode_entries`, `widget_small_layout_style_entries`, `pref_shuffle_behavior_entries`,
`pref_repeat_song_end_entries`, `pref_repeat_queue_end_entries`, `pref_album_shuffle_mode_entries`,
`pref_artist_shuffle_mode_entries`, `pref_shuffle_album_song_order_entries`,
`pref_shuffle_artist_song_order_entries`, `pref_shuffle_path_song_order_entries`,
`pref_previous_button_entries`, `pref_seek_controls_min_duration_entries`, `queue_next_mode_entries`,
`pref_queue_same_source_entries`, `pref_image_size_entries`, `pref_recursive_folder_action_entries`,
`pref_album_merge_field_entries`, `pref_tag_split_separator_entries`, `pref_play_on_startup_entries`,
`pref_lyrics_file_format_entries`, `pref_playlists_cutoff_entries`, `pref_update_mode_titles`,
`pref_lock_screen_wallpaper_entries` — all items are `@string/...` references only.

### `*_values` / number / technical arrays (34)
- `*_values` arrays (33, technical preference values):
  `pref_audio_focus_values`, `pref_decoder_mode_values`, `pref_backup_frequency_values`,
  `pref_appbar_mode_values`, `pref_song_video_display_mode_values`, `pref_notification_style_values`,
  `pref_notification_background_values`, `pref_song_title_mode_values`, `pref_hide_website_info_values`,
  `pref_tab_titles_mode_values`, `widget_small_layout_style_values`, `pref_shuffle_behavior_values`,
  `pref_repeat_song_end_values`, `pref_repeat_queue_end_values`, `pref_album_shuffle_mode_values`,
  `pref_artist_shuffle_mode_values`, `pref_shuffle_album_song_order_values`,
  `pref_shuffle_artist_song_order_values`, `pref_shuffle_path_song_order_values`,
  `pref_previous_button_values`, `pref_seek_controls_min_duration_values`, `queue_next_mode_values`,
  `pref_queue_same_source_values`, `pref_image_size_values`, `pref_recursive_folder_action_values`,
  `pref_album_merge_field_values`, `pref_tag_split_separator_values`,
  `pref_tag_split_separator_default_values`, `pref_play_on_startup_values`,
  `pref_lyrics_file_format_values`, `pref_playlists_cutoff_values`, `pref_update_mode_values`,
  `pref_lock_screen_wallpaper_values`.
- `pref_language_codes` — technical language codes, identical in both languages.

(Count note: 32 entries arrays + 33 `*_values` arrays + `pref_language_codes` = 66 arrays;
66 + 7 strings = 73 skipped names.)
