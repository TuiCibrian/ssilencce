# DOCS_DELTA

No documentation updates required. This is a lint-only opt-in annotation fix
with no user-facing behavior, API, schema or architectural impact.

- `docs/CODE_MAP.md`: no new files; `PlaybackStateWriter.kt` responsibilities unchanged.
- `docs/FEATURES.md`: no new features or behavior changes.
- `docs/MISSING_FEATURES.md`: no change.
- `docs/agents/domain.md`: no ADR; no ADR created (no architectural decision).
- `AGENTS.md`: no change.

## Decisions

- Opt-in scope: `@OptIn(UnstableApi::class)` is placed on the
  `PlaybackStateWriter` object. The flagged usages live inside the object's
  `init` writer loop (which cannot carry a Kotlin `@OptIn` annotation itself),
  and they are all references to `PersistentStorage.REPEAT_MODE`,
  `SHUFFLE_MODE`, `SHUFFLE_STATE`, `SHUFFLE_ORDER`, `LAST_INDEX`,
  `POSITION_IN_TRACK`, `WAS_PLAYING` and `PLAYBACK_STATE_QUEUE_ID`, whose
  `PersistentStorage` companion inherits the class-level Media3 `@UnstableApi`
  requirement. Object scope is the narrowest declaration that covers those
  writes without suppressing lint; no other declaration in the file is
  affected. Defaults, keys, write ordering and persistence behavior are
  unchanged.
