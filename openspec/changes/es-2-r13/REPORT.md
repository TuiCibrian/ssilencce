# es-2-r13 report

Input: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/refs/es-r13/missing-01.txt` (read-only)
Output: `app/src/main/res/values-es/strings_part2.xml`

## Validation script output

```
== es-2-r13 validation of app/src/main/res/values-es/strings_part2.xml ==
list lines: 680; unique names: 673
translated entries in XML: 644 (strings: 637, plurals: 7, arrays: 0)
skipped entries: 29
list lines accounted for: 680/680
well-formed XML: OK
duplicate names: 0
missing (translated or skipped): 0
placeholder errors: 0
type mismatches: 0
identical-text entries in XML: 0
translatable=false in list: 0
array length errors: 0
escape errors: 0
other problems: 0

SKIPPED (not written to values-es):
  ab_repeat_active_range | symbol-only format string
  downloads_duration_minus | symbol-only format string
  downloads_duration_plus | symbol-only format string
  edit_export_gif | technical format name (GIF)
  edit_format_portrait | ratio-only (4:5)
  edit_format_size | symbol-only format string
  edit_format_square | ratio-only (1:1)
  edit_format_story | ratio-only (9:16)
  edit_lines_count | counter-only format string
  edit_recent_meta | symbol-only format string
  edit_template_karaoke | identical in Spanish (Karaoke)
  edit_tool_audio | identical in Spanish (Audio)
  folder_breadcrumb_separator | symbol-only (›)
  folder_tree_counts | symbol-only format string
  image_crop_aspect_16_9 | ratio-only (16:9)
  image_crop_aspect_4_5 | ratio-only (4:5)
  image_crop_aspect_square | ratio-only (1:1)
  lyrics_sync_adjust_earlier | symbol-only value (−100ms)
  lyrics_sync_adjust_later | symbol-only value (+100ms)
  lyrics_sync_preview_none | symbol-only (—)
  lyrics_sync_speed_050 | symbol-only value (0.5×)
  lyrics_sync_speed_075 | symbol-only value (0.75×)
  lyrics_sync_speed_100 | symbol-only value (1×)
  reverb_experimental | identical in Spanish (Experimental)
  screencast_display_resolution | symbol-only format string
  screencast_instrumental | identical in Spanish (Instrumental)
  tempo_speed_suffix | symbol-only (x)
  tempo_step_decrease_symbol | symbol-only (−)
  tempo_step_increase_symbol | symbol-only (+)
```

Acceptance: **0 missing**, **0 placeholder errors**.

## Regional files

`app/src/main/res/values-es-rES/strings.xml` and `app/src/main/res/values-es-rUS/strings.xml`
were not modified (byte-identical; `git diff --name-only -- app/src/main/res/values-es-rES app/src/main/res/values-es-rUS` is empty).

- values-es-rES/strings.xml SHA-256: `4b04e449f0606a0b34ed025ce9c7174a7e21644b54a8b69b1e2fd4f5128d9824`
- values-es-rUS/strings.xml SHA-256: `89bb79b19209522ee90b94c08144ed69e52598d866eaf88ed2cb30d10c7d3bca`

## Report notes

- Every line of `missing-01.txt` (680 lines / 673 unique base names) is either translated in
  `strings_part2.xml` (644 entries: 637 strings + 7 plurals, each plural with `one`/`many`/`other`)
  or listed as SKIPPED below (29 names). No arrays, no `translatable="false"` items in this part.
- No machine translation service was used; every line was translated directly in batches.
- Terminology: fixed glossary from the run-13 brief was followed (cola, lista de reproducción /
  lista, aleatorio, repetir, letra/letras, letra sincronizada, portada, etiqueta, carpeta, artista
  del álbum, ecualizador, copia de seguridad, restaurar, ajustes, Reproducción en curso,
  temporizador, fundido cruzado, descarga/descargar, minirreproductor, widget, modo fantasma,
  proyección de pantalla). `values-es-rES` uses formal `usted`/“fonoteca”/“Configuración” and
  `values-es-rUS` uses `tú`/“playlist”/“carátula”; the fixed glossary and neutral `tú` form of the
  brief took precedence (library = “biblioteca”, settings = “ajustes”, playlist = “lista de
  reproducción”).
- `image_crop_zoom_label` / `image_crop_state` use “Ampliación” instead of identical “Zoom”.
- `folder_name_invalid` keeps `\\`; Android quote escapes `\"` are preserved where the English
  quoted the placeholder. No unescaped apostrophes.
- Placeholders, XML well-formedness, duplicate names, plural quantity coverage and escape usage were
  checked by the script above; `:app:processGithubDebugResources` gate result is in `PROGRESS.md`.

## SKIPPED

These names are intentionally not written to `values-es` (the brief forbids identical text in both
languages and identical-symbol/format-only entries); the default English resource already shows the
same text.
- `ab_repeat_active_range | symbol-only format string`
- `downloads_duration_minus | symbol-only format string`
- `downloads_duration_plus | symbol-only format string`
- `edit_export_gif | technical format name (GIF)`
- `edit_format_portrait | ratio-only (4:5)`
- `edit_format_size | symbol-only format string`
- `edit_format_square | ratio-only (1:1)`
- `edit_format_story | ratio-only (9:16)`
- `edit_lines_count | counter-only format string`
- `edit_recent_meta | symbol-only format string`
- `edit_template_karaoke | identical in Spanish (Karaoke)`
- `edit_tool_audio | identical in Spanish (Audio)`
- `folder_breadcrumb_separator | symbol-only (›)`
- `folder_tree_counts | symbol-only format string`
- `image_crop_aspect_16_9 | ratio-only (16:9)`
- `image_crop_aspect_4_5 | ratio-only (4:5)`
- `image_crop_aspect_square | ratio-only (1:1)`
- `lyrics_sync_adjust_earlier | symbol-only value (−100ms)`
- `lyrics_sync_adjust_later | symbol-only value (+100ms)`
- `lyrics_sync_preview_none | symbol-only (—)`
- `lyrics_sync_speed_050 | symbol-only value (0.5×)`
- `lyrics_sync_speed_075 | symbol-only value (0.75×)`
- `lyrics_sync_speed_100 | symbol-only value (1×)`
- `reverb_experimental | identical in Spanish (Experimental)`
- `screencast_display_resolution | symbol-only format string`
- `screencast_instrumental | identical in Spanish (Instrumental)`
- `tempo_speed_suffix | symbol-only (x)`
- `tempo_step_decrease_symbol | symbol-only (−)`
- `tempo_step_increase_symbol | symbol-only (+)`
