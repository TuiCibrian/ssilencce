# fixer-lint8-optin — docs delta

## Change

- `app/src/main/java/com/ssilencce/playback/LegacyPlayingQueueMigration.kt`: added the
  project's existing `androidx.annotation.OptIn` + `androidx.media3.common.util.UnstableApi`
  imports and annotated the class with `@OptIn(UnstableApi::class)`. The class reads the
  `PersistentStorage` playback preference keys, which Media3 marks as unstable API.
- `app/src/main/java/com/ssilencce/MainModule.kt`: moved the playback preference lookup for
  `LegacyPlayingQueueMigration` into a one-use private helper annotated with
  `@OptIn(UnstableApi::class)`, and updated the Koin binding to call it. No other consumer
  gained an opt-in.

## Impact

- Mechanical lint fix only: same preference file, same keys, same migration behavior, no
  schema change. The unstable opt-in stays scoped to the declarations that touch
  `PersistentStorage`.

## Doc updates

- None. No entry is needed in `docs/CODE_MAP.md`, `docs/FEATURES.md`,
  `docs/MISSING_FEATURES.md`, `AGENTS.md`, `docs/agents/domain.md`, and no ADR is required.

## Decisions

- Used the repository's existing `@OptIn(UnstableApi::class)` pattern instead of a lint
  suppression or `lint.xml` project-wide opt-in. No propagation to unrelated consumers.
