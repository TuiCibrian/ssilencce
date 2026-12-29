# Docs Delta (es-3-r13)

## docs/FEATURES.md

No change required. This change adds translations only; it does not add or alter a user-facing feature.

## docs/MISSING_FEATURES.md

No change required.

## docs/CODE_MAP.md

No change required. New resource file only:
`app/src/main/res/values-es/strings_part3.xml` — neutral Spanish part 3 (part of the shared
`values-es` translation layer; 587 strings + 1 plural; see `openspec/changes/es-3-r13/REPORT.md`).

## docs/agents/domain.md

No change required.

## AGENTS.md

No change required (the run-13 exception already authorizes `values-es` for es-* workers in the
orchestra protocol; nothing in the project code map changes).

## ADR

No ADR required (translation-resource-only change).

## Decisions

- **Library:** `biblioteca` (neutral), matching `values-es-rUS`; `values-es-rES` uses "Fonoteca"
  consistently, but the two regional files disagree, so the neutral term was chosen and noted here.
- **Randomize vs. existing Pure random:** `shuffle_mode_randomize_title` / `shuffle_randomize_mode_*`
  use "Al azar" / "Modo al azar" to stay distinct from the pre-existing special shuffle mode
  `shuffle_mode_pure_random`, already translated in the regional files as "Puro aleatorio" /
  "Aleatorio puro". `Shuffle` is "Aleatorio" per the fixed-term contract.
- **Shuffle verb in behavior copy:** `shuffle_behavior_all_songs` / `_below_current` use "Mezclar"
  (the existing regional verb for shuffle modes) while all labels use "aleatorio" per the contract.
- **Video:** `video` / `videos` without accent (RAE-preferred neutral form, valid in Spain and
  Latin America).
- **AI lyrics feature name:** "Letra con IA" (singular, matching Settings > Lyrics "Letra" and the
  per-song nature of the feature); "IA" is the Spanish abbreviation for AI.
- **Skipped entries (13):** left out of `values-es` so Android falls back to the default English
  resource (which is already identical/correct in Spanish): `downloads_lyrics_instrumental`,
  `tags_play_all_source`, `tags_row_description`, `legal`, `song_info_kbps`,
  `background_color_hex_hint`, `background_color_swatch`, `seek_to_hint`, `quick_access_tempo_title`,
  `ai_lyrics_preset_groq`, `ai_lyrics_preset_openai`, `crossfade_seconds`,
  `headset_click_delay_value`. See `REPORT.md` for reasons.
- **No device / no Kotlin work:** this is a strings-only brief; no source code, Room schema,
  versions, tests, or regional locale files were touched.
