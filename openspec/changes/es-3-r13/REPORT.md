# es-3-r13 Report — neutral Spanish part 3

Input: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/refs/es-r13/missing-02.txt` (read-only; 602 lines).
Output: `app/src/main/res/values-es/strings_part3.xml`.
Regional files `values-es-rES/strings.xml` and `values-es-rUS/strings.xml` were read only and remain byte-identical.

## Validation script output

```
output bytes 58557 BOM False
output resources 588 (strings 587, plurals 1), duplicates []
missing 0 []
unexpected 0 []
skipped 13 [...]
ERRORS 0
WARNINGS 0
summary: total lines in ref = 602 ; translated resources = 588 ; skipped = 13 ; missing = 0 ; placeholder errors = 0
```

Checks performed by the validation script (Python `xml.etree.ElementTree`, read-only on source):
- Well-formed XML (parsed successfully; UTF-8, no BOM).
- 588 unique resource names in output, 0 duplicates; no unexpected resources.
- Every one of the 601 unique names in the input is either present in the output or listed as SKIPPED.
- Placeholder multiset equality vs. source for every string (e.g. `%1$s`, `%2$d`, `%d`, ordering kept).
- Escape parity for non-apostrophe escapes (`\n` preserved in `media_codec_async_queueing_summary`);
  no unescaped `'`, no raw `"`; `&gt;` preserved via XML entity in `previous_button_restart`.
- `sleep_timer_songs_remaining`: `one`, `many` (same text as `other`) and `other` quantities;
  placeholders match `%d`.
- Trailing punctuation parity with source (`.`, `?`, `:`, `…`) and opening `¿`/`¡` for questions/exclamations.
- No array resources in the assigned part (`name#index` not present in `missing-02.txt`).
- No translation is identical to its English source (identical/format-only entries are SKIPPED below).

## SKIPPED (13 entries, reasons)

| Name | Reason |
| --- | --- |
| `downloads_lyrics_instrumental` | Identical in Spanish and English ("Instrumental") |
| `tags_play_all_source` | Format-only string (`%1$s = %2$s`), identical in both languages |
| `tags_row_description` | Format-only string (`%1$s, %2$s: %3$s`), identical in both languages |
| `legal` | Identical in Spanish and English ("Legal") |
| `song_info_kbps` | Format plus unit (`%1$d kbps`), identical in both languages |
| `background_color_hex_hint` | Format hint (`#RRGGBB`), identical in both languages |
| `background_color_swatch` | Identical in Spanish and English ("Color %1$s") |
| `seek_to_hint` | Format hint (`mm:ss`), identical in both languages |
| `quick_access_tempo_title` | Identical in Spanish and English ("Tempo"; regional files also use "tempo") |
| `ai_lyrics_preset_groq` | Product name (Groq), identical in both languages |
| `ai_lyrics_preset_openai` | Product name (OpenAI), identical in both languages |
| `crossfade_seconds` | Format plus unit (`%1$d s`), identical in both languages |
| `headset_click_delay_value` | Format plus unit (`%1$d ms`), identical in both languages |

These are intentionally absent from `values-es`; Android falls back to the default English resource,
which renders the same text. If the coordinator requires explicit entries for identical items in
`values-es` despite the brief's "never put identical text" rule, they can be added verbatim.

## Terminology / style notes

- Reused regional terminology: cola, lista de reproducción (short: lista), aleatorio, repetir,
  letra / letras, letra sincronizada, portada, etiqueta, carpeta, artista del álbum, ecualizador,
  copia de seguridad, restaurar, ajustes, Reproducción en curso, temporizador, fundido cruzado,
  sin pausas, descarga / descargar, minirreproductor, widget, modo fantasma.
- "tú" form throughout, sentence case, opening `¿`/`¡`, imperative buttons (Guardar, Elige, Toca,
  Desliza, Añade, Quitar), no voseo/"vosotros", no regional words ("dispositivo", "automóviles",
  "biblioteca", "video" unaccented).
- `biblioteca` chosen for "library" (neutral; `values-es-rES` uses "Fonoteca" but `values-es-rUS`
  uses "Biblioteca", so the regional files disagree).
- `Al azar` / `Modo al azar` used for "Randomize" to avoid colliding with the existing special
  shuffle mode `shuffle_mode_pure_random` ("Puro aleatorio" / "Aleatorio puro" in regional files).
- "AI lyrics" => "Letra con IA"; "Now Playing" => "Reproducción en curso"; "sleep timer" =>
  "temporizador" (in body copy); "backup" => "copia de seguridad".
- Product/technical names left untranslated: ssilencce, Aurora, Aurora Glass, Material, Android,
  YouTube, Instagram Stories, Groq, OpenAI, whisper-1, Claude, MediaCodec, FFmpeg, MP3, GIF, Wi-Fi,
  USB, Bluetooth, URL, HTTP, API, PIN, LYRICS_STATUS, Android Auto, widgets.
- Placeholders are in source order and exact; `%1$s`/`%s`/`%d` forms preserved as given.
- Route: strings-only brief; no Kotlin, Room, version, test, or other-locale changes.
- Build gate: `:app:processGithubDebugResources` through `.orchestra/build-gate.ps1` — exit=0,
  `BUILD SUCCESSFUL in 1m 8s` (40 actionable tasks: 14 executed, 26 from cache; log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\es-3-r13.log`). No Kotlin compile,
  assemble, lint, emulator or device command was run.
