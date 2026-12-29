# Tasks — es-4-r13

- [x] Read `values-es-rES`/`values-es-rUS` and reuse their terminology (portada, cola,
      aleatorio, repetir, letra, etiqueta, carpeta, artista del álbum, ecualizador, etc.).
- [x] Translate every name in `missing-03.txt` into
      `app/src/main/res/values-es/strings_part4.xml` (587 strings + 3 plurals).
- [x] Keep placeholders, escapes, `\n`, quotes and `&amp;` intact; use plural `one`,
      `many`, `other`.
- [x] Document 22 SKIPPED identical/brand/pattern entries with reasons.
- [x] Validate XML well-formedness, duplicate names, placeholder equality, plural items and
      coverage (`missing: 0`, `placeholder errors: 0`).
- [x] Run `:app:processGithubDebugResources` through the shared one-slot build gate
      (BUILD SUCCESSFUL, exit=0).
- [x] Self-review diff and write `STATUS`.
