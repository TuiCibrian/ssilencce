# DOCS_DELTA

No documentation updates required. This is a lint-only compatibility fix
with no user-facing behavior, API, schema or architectural impact: the
defaults (`UNSET` for sample rate / channel count, `ENCODING_PCM_16BIT`
for PCM encoding) and the downstream validation are unchanged.

- `docs/CODE_MAP.md`: no new files; `LameMp3Transcoder.kt` responsibilities unchanged.
- `docs/FEATURES.md`: no new features or behavior changes.
- `docs/MISSING_FEATURES.md`: no change.
- `docs/agents/domain.md`: no ADR; no ADR created (no architectural decision).
- `AGENTS.md`: no change.

## Decisions

- API 26-safe equivalent: `if (format.containsKey(key)) format.getInteger(key) else <default>`
  (single-arg `getInteger` and `containsKey` are available well below API 26).
  This matches the existing pattern in `ReplayGainDecoder.toReplayGainFormat`
  and `EditMediaExporter`. A try/catch around the single-arg getter was
  rejected: `containsKey` is the documented guard and keeps the missing-key
  case explicit without catching unrelated failures. The string constant
  `MediaFormat.KEY_PCM_ENCODING` is a compile-time constant (inlined), so
  referencing it does not add a runtime API requirement; it was already
  used this way in `src/main` with lint green.
- No `@RequiresApi` / lint suppression: the fix makes the code actually run
  on API 26-28 instead of hiding the requirement.
