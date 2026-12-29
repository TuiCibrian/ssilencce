# RETEST — es-qa-fix-r13 (targeted final QA list)

Only the changed surfaces below; do not repeat the full locale/screen sweep. Use the final
integrated RUN13 APK; preserve/restore the populated baseline and silent-emulator rules from
the coordinator's QA assignment as usual. Capture text dump (+ screenshot where useful) per
case; 1.0/1.3 refer to system font scale. `es` = neutral picker `Español`.

| ID | Locale(s) | Scale | Route | Assertions |
| --- | --- | --- | --- | --- |
| R1 | es-419, es-ES, es | 1.0 (es-419 also 1.3) | Settings > About (Acerca de) | GitHub/email icon buttons expose Spanish accessibility labels: es-419 "Ver perfil en GitHub" / "Enviar email"; es-ES and es "Ver perfil en GitHub" / "Escribe un email" (no "GitHub profile"/"Write an email"). Contributor names/info/URLs still present/unchanged; English 1.0 still "View profile on GitHub"/"Write an email". |
| R2 | es-419, es-ES, es, en | 1.3 (es-ES also 1.0; en 1.0) | Open drawer > Playlists (Listas / Playlists) | RecyclerView first row starts below the header (~y ≥ 140 px in 540×1200 dump, not y=0); no text overlaps the status-bar clock; toolbar title is visible at top; first row is "Todas las canciones" (es-ES same via regional) / "All songs" (en); list scrolls normally. |
| R3 | es-419, es-ES | 1.0 and 1.3 | Player overflow > Sleep timer (Programador/Temporizador de apagado) | Full title "Detener solo la música si la app está en primer plano" visible without ellipsis (wraps to 2 lines); quick chips "15 minutos"/"45 minutos" fully readable in es-419 1.3 (no "15 minu…"), "15 min"/"45 min" in es-ES, and all four chips are clickable (tapping 15/45 sets duration). |
| R4 | es-419 | 1.3 | Home (Aurora cards) | Card "Más reproducidas" shows the whole word "reproducidas" (wraps at the space if needed; no "reproducida"+"s" mid-word break); "Últimas agregadas", "Historial", "Reproducir todo en aleatorio" readable; cards still 2×2 and clickable. |
| R5 | es-419, es-ES | 1.3 (es-419 also 1.0) | Settings > Appearance (Apariencia) > theme selector | "Automático" is fully visible in the first toggle button (no "Autom…"); Claro/Oscuro fully visible; buttons still select themes. |
| R6 | es-419, es-ES, es | 1.3 (es-419 also 1.0) | Player repeat button > Repeat options modal (Advanced/Avanzado tab; also Basic once) | Labels fully readable without ellipsis: "Detener tras esta canción", "Reproducir la siguiente", "Cargar la siguiente y pausar" (1–2 lines allowed, no `…`); Basic tab rows/summaries visible or scrollable without clipped ellipsis; selecting a mode still works. |
| R7 | es-419, es-ES, es | 1.3 | Settings > Pantalla de bloqueo page | Page title "Pantalla de bloqueo" fully visible without ellipsis; Settings root row shows "Pantalla de bloqueo" with its "Controles de reproducción…" summary; inner switches/options unchanged. |
| R8 | es-419, es-ES | 1.0 and 1.3 | Settings root (profile card) and Home > profile | Settings card summary fully readable (new hint "Añade tu nombre, foto y biografía para personalizar el perfil.") in ≤2 lines, no `…`; on Profile, "53 canciones" stat fully visible (no "53 cancion…"), and favorite card headers "CANCIÓN PRINCIPAL"/"ÁLBUM PRINCIPAL" fully visible on 1–2 lines (no `CANCIÓN PRIN…`/`ÁLBUM PRINCI…`); values/stats unchanged. |
| R9 | es-419, es-ES | 1.3 | Settings > Advanced > Backup app data (Respaldo de datos) | Dialog title "Contenido de la copia de seguridad" fully visible; option "Personalización de la interfaz + preajustes" and summaries "Incluye tu foto de perfil local.", "Incluye los ajustes y el preajuste de la interfaz.", "Incluye las traducciones manuales y automáticas por canción e idioma.", "Incluye videos y GIF por canción (hasta 50 MiB cada uno)." (or sized variant) fully readable without `…` (wrap allowed, scroll if needed); checkboxes/confirm/cancel still work. |
| R10 | es-419, es-ES | 1.3 | Player overflow > Create edit (Crear edición) | Header title "Crear edición" fully visible on ≤2 lines (no "Crear edic…"); template labels "Tarjeta", "Karaoke", "Bucle de portada" (2 lines, full), "Sencillo" (neutral `values-es`; no "Minimali…"), "Resumen" visible; selecting templates still updates preview. |
| R11 | en | 1.0 | Same changed shared surfaces: Playlists, Sleep timer, Repeat options, Backup dialog, Create edit, Appearance | English strings are unchanged (e.g., "All songs", "Create edit", "Cover loop", "Minimal", "Auto"), Playlists header no longer overlaps status bar, and the compacted layouts are not clipped. |

## Coverage notes

- R1–R10 cover F6–F15/F21 in the three Spanish picker modes (es-419 / es-ES / es) at their
  reported scales; neutral `es` at 1.3 can reuse R1/R2/R6/R7/R8/R9/R10 spot checks.
- Expected neutral `values-es` strings changed: `sleep_timer_stop_only_music_in_foreground_title`,
  `lock_screen_player_title`, `repeat_play_next_song`, `repeat_stop_after_this_song`,
  `repeat_mode_load_next_pause`, `profile_card_create_hint`, `edit_template_minimal`,
  `backup_ui_customization_summary`, `backup_lyrics_translations_summary`,
  `backup_song_videos_summary` (see FIX_REPORT.md).
- Frozen regional findings F1–F5/F16–F20 are legacy exceptions and need no retest.
- No emulator/device QA was run by this fixer; this list is for the assigned QA worker.
