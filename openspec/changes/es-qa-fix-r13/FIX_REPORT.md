# FIX_REPORT — es-qa-fix-r13

Scope: only the actionable [N] findings F6–F15 and shared-layout F21 from the archived final
Spanish QA (`emulator-qa-es-r13`). F1–F5/F16–F20 ([R] legacy regional / BLOCKED) are untouched
per brief. No version, dependency, Room schema, test configuration, metadata, README,
contributor, maintained-doc or other-locale edit. No emulator/adb, no raw Gradle, no
three-flavor build here (the full five-task gate follows integration). Regional Spanish files
remain byte-identical to BASE:
`values-es-rES` `4b04e449f0606a0b34ed025ce9c7174a7e21644b54a8b69b1e2fd4f5128d9824`,
`values-es-rUS` `89bb79b19209522ee90b94c08144ed69e52598d866eaf88ed2cb30d10c7d3bca`.

Widths below are GoogleSansFlex measurements at density 210 dpi and font scale 1.3 against the
actual viewport widths from the archived screenshot/hierarchy evidence.

## F6 — About accessibility labels (hardcoded English)

**File:** `ui/screen/about/AboutScreen.kt`

Replaced the two hardcoded `contentDescription` literals with the existing localized keys
`stringResource(R.string.view_profile_on_github)` and
`stringResource(R.string.write_an_email)`. These already exist in English and in both regional
Spanish files (es-rES: "Ver perfil en GitHub" / "Escribe un email"; es-rUS: "Ver perfil en
GitHub" / "Enviar email"), so no duplicate key was added to `values-es` (the neutral file only
holds keys missing from the regional files; neutral `es` resolves regional keys through the
system fallback verified by QA). Contributor names, info and URLs are unchanged.

## F7 — Playlists header / status-bar overlap (all locales, 1.0 and 1.3)

**Root cause:** `AuroraHeaderScroll` reserves the transparent pinned app-bar height as
`RecyclerView` top padding. For Playlists the adapter already has the shortcut header rows on
the first layout, so padding arrives after the RecyclerView has laid out. `LinearLayoutManager`
then anchors the existing first child at its old pixel offset, leaving the list effectively
scrolled by the new padding (shortcut header at y=0 behind the status bar and toolbar title
already faded). Other lists happened to have no children on the first pass.

**File:** `ui/theme/AuroraHeaderScroll.kt`

`applyPinnedHeaderSpace()` now returns whether it changed the padding while the RecyclerView
was at the top; in that case `apply()` calls `recyclerView.scrollToPosition(0)` and posts one
re-apply pass so the pending anchor resolves to position 0 below the header and the title
alpha is recomputed. Lists already scrolled (e.g. restored scroll) keep their existing anchor.
This is shared by all pinned headers (Playlists, English, es-ES and other lists).

## F8 — Sleep timer foreground-only meaning and 15/45-minute chips

**Files:** `ui/screen/sleeptimer/SleepTimerScreen.kt`, `res/values-es/strings.xml`

- Quick duration chips replaced the fixed-weight `Row` (4 × `weight(1f)` with maxLines 1 +
  ellipsis) with a `FlowRow` of content-sized `OutlinedButton`s (`8dp` spacing, `ShapeDefaults.Small`,
  8dp horizontal padding, no ellipsis). At 1.3 the es-419 frozen labels `15 minutos`,
  `45 minutos`, `1 hora`, `2 horas` total ≈448 px (text 101.6+106.2+55.8+68.9 + padding 84 +
  gaps 31.5) against ≈477 px available, so all four fit on one row; they wrap cleanly if a
  locale/scale needs more room. Chips stay fully tappable.
- `SwitchButton` titles now wrap up to 3 lines. Neutral title shortened from 78 chars to
  `Detener solo la música si la app está en primer plano` (full foreground-only meaning kept;
  the existing summary string is unchanged). Measured width ≈596 px at 1.3 over a ≈346 px
  text column = 2 lines (previously single-line ellipsis at 1.0/1.3). Applies to all Spanish
  locales because the key is neutral-only.

## F9 — Home card mid-word split

**File:** `ui/component/compose/aurora/AuroraHomeActions.kt`

`ActionTile` compacted horizontal padding 12→8 dp, icon gap 12→8 dp, icon box 38→32 dp and
label 13.5→13 sp. Text column grows from ≈135 px to ≈159 px; the frozen es-419 word
`reproducidas` (13 sp SemiBold at 1.3) measures ≈141 px, so `Más reproducidas` wraps at the
space (`Más` / `reproducidas`) with no mid-word break; `Últimas agregadas`, `Historial` and
`Reproducir todo en aleatorio` also fit. No string override for the frozen regional label.

## F10 — Appearance theme selector clipping

**File:** `res/layout/preference_general_theme.xml`

All three `MaterialButton`s now use 4 dp start/end padding and 13 sp text (kept single-line).
Button width ≈141.7 px → content ≈131 px; frozen regional `Automático` at 13 sp Medium 1.3
measures ≈121 px (+~2 px tracking) and fits without `Autom…`. English `Auto/Light/Dark` stay
comfortably inside.

## F11 — Repeat option labels clipping

**Files:** `ui/component/compose/container/AuroraRows.kt`, `res/values-es/strings.xml`

Shared `AuroraChoiceRow` label `maxLines` 1→2 and summary 1→3 (used by repeat options and all
choice modals; rows grow only when needed). Neutral labels shortened in existing keys:
`Reproducir la siguiente` (263 px), `Detener tras esta canción` (292.5 px),
`Cargar la siguiente y pausar` (317.5 px vs ≈316 px label column — at worst wraps to 2 lines,
never ellipsized; previously 413 px single-line clip). Other repeat labels already fit.

## F12 — Lockscreen settings title clipping

**File:** `res/values-es/strings.xml`

Neutral `lock_screen_player_title`: `Reproductor en pantalla de bloqueo` → `Pantalla de bloqueo`
(concise, natural settings-page title matching the Android screen name; the page content and
root summary still state "reproductor en pantalla de bloqueo"). Measured ≈332 px at 1.3 vs the
≈355–357 px toolbar title area (old text ≈607 px clipped to `Reproductor en pantall…`); also
fits the lock-screen top bar at 13 sp. Key is neutral-only so es-ES/es/es-419 all improve; no
other-locale fallback regression.

## F13 — Settings profile card, profile stats and card headers

**Files:** `ui/component/compose/profile/ProfileSettingsCard.kt`,
`ui/screen/profile/ProfileScreen.kt`, `res/values-es/strings.xml`

- Settings profile card summary now `maxLines = 2`; neutral hint shortened to
  `Añade tu nombre, foto y biografía para personalizar el perfil.` (≈555 px at 1.3 over a
  ≈345 px column = 2 lines, well inside the ≈690 px two-line budget; previously clipped at 1
  line at both 1.0 and 1.3).
- Profile stat cell horizontal padding 8→4 dp and value text `maxLines = 2`, centered. Cell
  content width ≈155 px; `53 canciones` at 14 sp SemiBold 1.3 measures ≈149 px (+~2 px
  tracking), so it fits on one line or wraps as `53` / `canciones` cleanly if needed; no
  ellipsis.
- Favorite-card eyebrow label now `maxLines = 2`; `CANCIÓN PRINCIPAL` (≈184 px) and
  `ÁLBUM PRINCIPAL` (≈160 px) wrap at the space into two lines inside the ≈151 px label area
  (`CANCIÓN` / `PRINCIPAL`) instead of `CANCIÓN PRIN…` / `ÁLBUM PRINCI…`.

## F14 — Backup content dialog title/summaries

**Files:** `ui/component/compose/container/AuroraRows.kt`, `res/values-es/strings.xml`

`AuroraChoiceRow` label wraps up to 2 lines and summary up to 3 lines (see F11). Neutral
summaries shortened (no placeholders): `Incluye los ajustes y el preajuste de la interfaz.`,
`Incluye las traducciones manuales y automáticas por canción e idioma.`,
`Incluye videos y GIF por canción (hasta 50 MiB cada uno).` At 1.3 the option label
`Personalización de la interfaz + preajustes` wraps to two lines inside ≈360 px, and each
summary fits in ≤2 of its 3 allowed lines; the modal content column stays scrollable as before.
`Incluye tu foto de perfil local.` still fits one line.

## F15 — Edit editor title and template labels

**Files:** `ui/screen/edits/ImageEditorScreen.kt`, `res/values-es/strings.xml`

- `EditorTopBar` title `maxLines` 1→2: `Crear edición` (≈175 px at 1.3) wraps as
  `Crear` / `edición` inside the ≈152 px title area instead of `Crear edic…`; top-bar row grows
  only for that line.
- `TemplateCard` label `maxLines` 1→2 with centered alignment. `Bucle de portada` wraps into
  two lines inside the 78 dp (≈102 px) card; neutral `edit_template_minimal` changed
  `Minimalista` (≈109 px, clipped even as one word) → `Sencillo` (≈73 px), natural and fully
  visible. Other template labels already fit.

## F21 — es-ES shared-layout findings

Covered by the same shared code/neutral-key fixes, because every changed `values-es` key was
verified absent from both regional files (no neutral override of regional text):
Playlists header overlap → F7 shared `AuroraHeaderScroll`; sleep-timer label → F8 neutral title
+ wrapping `SwitchButton`; profile card → F13 neutral hint + 2 lines; backup dialog → F14 shared
wrapping + neutral summaries; edit editor → F15 wrap + neutral template label; profile stats
and card headers → F13 shared layout. Frozen regional keys (`auto_theme_name`, `x_songs`,
`sleep_timer_15_mins`/`45_mins`, `top_tracks_label`, etc.) were not touched — long regional
labels are handled by layout only. No broad visual redesign or unrelated cleanup.

## Ellipsis dispositions

`TextOverflow.Ellipsis` was kept only as a defensive upper bound after raising the line
limits; no affected Spanish string reaches it at 1.0 or 1.3 per the measured widths above:

- `SleepTimerScreen.SwitchButton` maxLines 3: title needs 2 lines at 1.0/1.3. Chips no longer
  use ellipsis at all.
- `AuroraChoiceRow` label 2 / summary 3: F11 labels fit 1–2 lines; F14 title fits 2 lines and
  summaries ≤2 lines.
- `ProfileSettingsCard` summary 2: shortened hint fits 2 lines at 1.0/1.3.
- `ProfileStatCell` value 2: `53 canciones` fits 1 line (or 2 centered); no ellipsis.
- `FavoriteCard` label 2: headers wrap to 2 lines at 1.3.
- `ImageEditorScreen` top-bar title 2 and template labels 2: `Crear edición` / `Bucle de
  portada` fit 2 lines, `Sencillo` 1 line.
- `preference_general_theme.xml` buttons stay `singleLine` but `Automático` fits at 13 sp with
  4 dp padding (≈123 px vs ≈131 px content); no visible ellipsis.

## Verification (evidence)

| Check | Result |
| --- | --- |
| `python -X utf8 openspec/changes/es-merge-r13/validate.py` | `RESULT: OK` — values-es 2151 resources (2131 strings, 11 plurals, 9 arrays); 0 placeholder/escape/order errors; regional hashes unchanged |
| `scripts/ktlint.ps1 format` + `check` on all 8 touched Kotlin files | exit 0, no findings |
| `.orchestra/build-gate.ps1 -Tasks ':app:processGithubDebugResources'` | BUILD SUCCESSFUL, exit=0; log `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\es-qa-fix-r13.log` |
| `git diff --check` | clean |
| Self-review | 10 source/resource files only (below) + openspec reports; no debug code, unused imports removed (`ButtonGroupDefaults`), no unrelated edits |

Changed files: `ui/screen/about/AboutScreen.kt`, `ui/theme/AuroraHeaderScroll.kt`,
`ui/component/compose/container/AuroraRows.kt`,
`ui/component/compose/aurora/AuroraHomeActions.kt`,
`ui/component/compose/profile/ProfileSettingsCard.kt`,
`ui/screen/profile/ProfileScreen.kt`, `ui/screen/sleeptimer/SleepTimerScreen.kt`,
`ui/screen/edits/ImageEditorScreen.kt`,
`app/src/main/res/layout/preference_general_theme.xml`,
`app/src/main/res/values-es/strings.xml`.

No Kotlin compile gate was run here per the brief (full five-task gate follows integration);
the edited Kotlin is ktlint-clean and the resource gate compiled resources successfully. No
emulator/device QA was performed (off-device brief); visual verification is delegated to the
targeted retest list in `RETEST.md`.
