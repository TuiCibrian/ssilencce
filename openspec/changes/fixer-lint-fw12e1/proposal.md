# Fixer: run-12 fw12e lint opt-in errors in PlaybackStateWriter

## Why

The parent pair2 lint report flags 18 concrete `UnsafeOptInUsageError` errors
(`androidx.annotation.experimental`) in
`app/src/main/java/com/ssilencce/playback/PlaybackStateWriter.kt` at lines
73-86. `PlaybackStateWriter` writes the `PersistentStorage` playback-state
preference keys, and `PersistentStorage` is a Media3 class annotated
`@UnstableApi`; its companion constants inherit that opt-in requirement, so
each `putInt`/`putBoolean`/`putString`/`putLong`/`remove` referencing them
fails lint. Compilation succeeds, but lint errors fail the build
(`abortOnError = true`).

## What Changes

- Annotate the `PlaybackStateWriter` object with the AndroidX
  `@OptIn(UnstableApi::class)` marker (`androidx.annotation.OptIn` plus
  `androidx.media3.common.util.UnstableApi`), the same pattern already used
  by other playback classes (`PersistentStorage`, `PlaybackService`,
  `CrossfadePlayer`, ...).
- No behavior, key, ordering or persistence change; no lint suppression,
  baseline, version, test, config or translated-string change.
