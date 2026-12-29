# DOCS_DELTA — es-4-r13

## Maintained docs
No changes required to `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `docs/CODE_MAP.md`,
`AGENTS.md`, `docs/agents/domain.md` or ADRs: this change only adds the neutral Spanish
resource part `app/src/main/res/values-es/strings_part4.xml` for existing strings.

## Decisions
- Style: neutral Spanish, `tú` form, imperative buttons, sentence case, opening `¿`/`¡`,
  reusing regional terms where they exist (portada, cola, aleatorio, repetir, letra,
  etiqueta, carpeta, artista del álbum, ecualizador, copia de seguridad, restaurar,
  ajustes, minirreproductor, modo fantasma, proyección de pantalla). Where the regional
  files disagreed (`Configuración` in rES vs `Ajustes` in rUS), the brief's fixed term
  (`ajustes`) was used.
- Product/technical names kept untranslated: ssilencce, Aurora, AutoEq, ReplayGain,
  Last.fm, ListenBrainz, MusicBrainz, Deezer, Spotify, YouTube, Instagram, Groq, OpenAI,
  Claude, Chromecast, Android Auto, ML Kit, API, URL, LRC, TTML, GIF, FFmpeg, MediaStore,
  plus OEM vendor names, M3U/M3U8/PLS, CSV, QR, PIN, AMOLED, OEM, Compose, Wi-Fi.
- Plurals: all three plurals (`ghost_song_count`, `ghost_folder_count`,
  `ghost_mode_summary_folders`) contain `one`, `many` and `other`; `many` mirrors `other`
  with `de` (`%1$d de canciones ocultas`, `%1$d de carpetas`, `%1$d de carpetas fantasma`).
- SKIPPED (22, kept out of `values-es` because the text is identical in both languages):
  `ghost_pin_label` (PIN), `oem_xiaomi`, `oem_huawei`, `oem_samsung`, `oem_oppo`,
  `oem_realme`, `oem_vivo`, `oem_asus`, `oem_generic` (Android), `audio_focus_normal`
  (Normal), `export_format_m3u`, `export_format_m3u8`, `export_format_pls`,
  `aurora_appearance_title` (Aurora Glass product look name), `ui_customizer_group_aurora`
  (Aurora), `ui_customizer_preview_artist` (ssilencce), `ui_customizer_color_swatch`
  (`Color %1$s`), `ui_customizer_percent` (`%1$d%%`), `ui_customizer_dp` (`%1$d dp`),
  `repeat_options_summary` (`%1$s · %2$s`), `profile_recap_page_of` (`%1$d / %2$d`),
  `profile_recap_month_label` (`%1$s %2$d`).
- `ui_customizer_preview_title` (`Midnight Drive`) translated as `Paseo de medianoche`
  since it is a fictional preview label, not a product/technical name.
