# DOCS_DELTA — es-merge-r13

This change is a translation/accessibility-string change: it merges the four neutral Spanish
part files into `app/src/main/res/values-es/strings.xml`, polishes Spanish terminology and
fixes a few hardcoded English UI strings by moving them to `values/strings.xml` +
`values-es/strings.xml`. No architecture decision, version, dependency, Room schema or test
change.

## docs/FEATURES.md

Add to the localization / language section (or wherever language support is described):

- **Neutral Spanish (`values-es`)**: one merged neutral Spanish resource file supplies all
  strings missing from the regional `values-es-rES` and `values-es-rUS` files (which stay
  unchanged). `generateLocaleConfig` adds `es` next to `es-ES` and `es-US`; the in-app language
  picker lists three Spanish entries: “Español” (`es`, neutral), “Español (Latinoamérica)”
  (`es-419`) and “Español (España)” (`es-ES`). `es-MX` and other regional Spanish locales
  resolve the new strings from `values-es`; `es-ES`/`es-US` use their regional file first and
  fall back to `values-es` for missing keys.
- **Localized accessibility/edge strings**: widget control descriptions (previous, next,
  play/pause, favorite, shuffle, repeat, album art), equalizer profile action descriptions,
  browser/file-picker/share error toasts, crash-report description, unknown album fallback,
  tip icon and scrobbling login descriptions now use string resources instead of hardcoded
  English.

## docs/MISSING_FEATURES.md

No change required.

## docs/CODE_MAP.md

Add under `res/` (or replace any note about `values-es/strings_part*.xml`):

- `app/src/main/res/values-es/strings.xml` — merged neutral Spanish translations (2150
  resources: 2130 strings, 11 plurals, 9 string-arrays) covering strings missing from the
  unchanged regional `values-es-rES/strings.xml` and `values-es-rUS/strings.xml`; resources
  follow `values/strings.xml` order with the 9 arrays (`pref_language_names` and the 8
  `battery_guide_steps_*` arrays) from `values/arrays.xml` at the end. Includes the 4
  `backup-big-videos-r13` keys and 11 new base keys added for previously hardcoded UI text.

Optional entries for changed Kotlin files (behaviour unchanged; only literal strings replaced
by resources): `ui/component/compose/TipView.kt`, `extensions/ContextExt.kt`,
`extensions/IntentExt.kt`, `ui/screen/error/ErrorActivity.kt`,
`ui/screen/scrobbling/ScrobblingServiceLoginFragment.kt`,
`ui/screen/equalizer/EqualizerScreen.kt`, `ui/screen/tageditor/SongTagEditorActivity.kt`,
`core/appwidgets/{CardWidget,FullWidget,SsilencceGlanceWidget,WidgetComponent}.kt`.

## AGENTS.md

Update the `res/` bullet in the Repository Code Map to mention the neutral Spanish overlay, e.g.:

- `values-es/strings.xml` — neutral Spanish fallback layer (merged from the former
  `strings_part1..4.xml`, deleted) for strings missing from the untouched regional
  `values-es-rES` and `values-es-rUS` files; includes `pref_language_names` (42 items with
  neutral “Español”, “Español (Latinoamérica)” and added “Español (España)”) and OEM battery
  guide arrays. `values/arrays.xml` gained `Spanish (Spain)` / `es-ES` for that third entry.
  `generateLocaleConfig` therefore lists `es` alongside `es-ES`/`es-US`.
- `values/strings.xml` gained 11 accessibility/edge-case keys (`action_toggle_favorite`,
  `no_browser_installed`, `file_picker_not_found`, `could_not_share_file`, `unknown_album`,
  `equalizer_profile_edit`, `equalizer_profile_delete`, `tip_icon_content_description`,
  `scrobbling_user_icon`, `open_in_browser`, `crash_report_description`) used by widgets,
  toasts, dialogs and content descriptions.

(Also remove any stale mention that neutral Spanish lives in `values-es/strings_part*.xml`.)

## docs/agents/domain.md

No change required (no new ADR).

## ADR

No architectural decision; no ADR required.

## Decisions

- **Merge**: parts 1-4 merged into `values-es/strings.xml` in `values/strings.xml` order;
  the 9 arrays not in `strings.xml` follow in `values/arrays.xml` order; part files deleted.
- **Video**: unified on unaccented `video`/`videos` (RAE-preferred/neutral, already dominant
  in parts 2-4) instead of Spain `vídeo`. Three entries that would be byte-identical to
  English (`edit_export_video` = “Video”, `downloads_video_tag` = “Video”,
  `edit_export_instagram` = product name “Instagram Stories”) are omitted from `values-es`
  and listed as justified skips per the brief's “never identical” rule.
- **App**: unified on feminine `la app` / `apps` for prose and UI (short, neutral, already
  dominant in the parts) and removed `aplicación` prose; Android's own settings path keeps
  `Ajustes → Aplicaciones` matching the system menu label and the OEM arrays.
- **Regional disagreements**: neutral glossary/contract wins where es-rES (usted, fonoteca,
  Configuración) and es-rUS (playlist, carátula) disagree: biblioteca, ajustes,
  lista de reproducción (short lista), portada, tú imperatives. Documented in `REPORT.md`.
- **Other unifications**: shuffle Randomize = “Al azar / Modo al azar” (no “aleatorización”),
  hue = “Tono” (no “Matiz”), top lists = “Listas principales”, tap verbs = “Toca/Tocar”
  (no imperative “pulsar”), seeking = “desplazamiento” with “barra de progreso” for the seek
  bar (avoiding scrollbar wording), headset seek actions = “retroceder/avanzar”.
- **Coverage**: 3212 base resources; 3065 covered by `values-es` + regional files; 147
  justified skips (8 `translatable="false"` grid sizes, 73 identical/technical/format-only
  strings, 32 `@string`-only arrays, 33 value arrays, 1 language-code array). Full list in
  `REPORT.md`.
- **Locale config**: `values-es` adds `es` to AGP's generated `locales_config.xml`, confirmed
  with the generated files (`es`, `es-ES`, `es-US`); `values/arrays.xml` (+ `values-es`
  `pref_language_names`) has three Spanish picker entries: “Español” (`es`), “Español
  (Latinoamérica)” (`es-419`) and added “Español (España)” (`es-ES`). es-MX resolves
  `values-es` directly, es-ES and es-US use regional files first and fall back to `values-es`.
  `:app:processGithubDebugResources` passed after `BUILD_RELEASED`.
- **Hardcoded English**: fixed 11 clear UI-visible cases by adding 11 base keys + Spanish
  translations and replacing literals in 11 Kotlin files (widget content descriptions, toasts,
  crash share text, content descriptions, unknown album fallback). Listed but not changed:
  AboutScreen labels (contributor-info rule 9), EqualizerManager built-in preset names,
  DownloadsQueue copied-diagnostic labels, dynamic exception-detail passthroughs
  (audio cutter, ReplayGain, batch tag editor, catalog) — full file/line table in
  `REPORT.md`. No seek-control files (`VideoHiddenControls.kt`, `VideoChromeAutoHide.kt`,
  `VideoOverlayLyrics.kt`, `SeekCancelPill*.kt`) were edited; no hardcoded English UI literals
  found there in this seeded revision.
- **Formatting/build**: touched Kotlin files only had literal-to-resource edits; ktlint check
  passed. Only `:app:processGithubDebugResources` was run through the one-slot gate (after
  `BUILD_RELEASED`), twice, both `BUILD SUCCESSFUL`; `validate.py` returns `RESULT: OK`.
  `values/arrays.xml` gained the `Spanish (Spain)` / `es-ES` picker entry.
