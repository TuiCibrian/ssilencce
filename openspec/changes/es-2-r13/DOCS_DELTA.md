# Documentation delta for es-2-r13

No maintained documentation edits are required for this translation-only change:
`app/src/main/res/values-es/strings_part2.xml` is a new Spanish resource file and no Kotlin source,
setting, preference, behavior, architecture, or regional `values-es-rES` / `values-es-rUS` file
changed. No ADR is needed.

If the docs agent tracks translation resources, the only optional note for `docs/CODE_MAP.md`
under `res/` is: `values-es/strings_part2.xml` — neutral Spanish part 2 added by run 13 (translated
from `missing-01.txt`), regional files unchanged.

## Decisions

- Neutral Spanish in `tú` form (imperative buttons), sentence case, no trailing period unless the
  English has one; fixed glossary terms from the run-13 brief were used verbatim (cola, lista de
  reproducción/lista, aleatorio, repetir, letra/letras, letra sincronizada, portada, etiqueta,
  carpeta, artista del álbum, ecualizador, copia de seguridad, restaurar, ajustes, Reproducción en
  curso, temporizador, fundido cruzado, descarga/descargar, minirreproductor, widget, modo fantasma,
  proyección de pantalla).
- The two regional files disagree on several terms (`values-es-rES` uses formal `usted`, "fonoteca",
  "Configuración", "pantalla de reproducción"; `values-es-rUS` uses `tú`, "biblioteca", "app",
  "playlist", "carátula"), so there was no single consistent regional variant to follow; the
  brief's fixed glossary and neutral `tú` form took precedence. `library` is rendered as
  "biblioteca" (matches `values-es-rUS` and avoids the Spain-specific "fonoteca").
  `settings` is "ajustes" throughout, `playlist` is "lista de reproducción" / "lista", `cover` is
  "portada".
- 29 list names whose Spanish text would be byte-identical to the English source were not written
  to `values-es` (per brief), and are listed as SKIPPED with reasons in `REPORT.md` (ratios
  1:1/4:5/16:9/9:16, symbol-only strings and format-only strings such as `%1$s · %2$s`, and words
  with the same spelling in Spanish: GIF, Karaoke, Audio, Instrumental, Experimental). They use the
  default English resources, which show the same text.
- `image_crop_zoom_label` / `image_crop_state` use "Ampliación" instead of "Zoom" so the text is
  not identical to English.
- Plurals include `one`, `many` and `other`; `many` mirrors `other` with "de" where Spanish
  grammar requires it (e.g. "%d de canciones"), matching the style of the regional files.
- `\` escape in `folder_name_invalid` is preserved as `\\`; Android quote escapes `\"` are preserved
  in the four quoted string names. No apostrophes are needed in the Spanish text.
- No machine translation service was used; all lines were translated directly by the worker.
