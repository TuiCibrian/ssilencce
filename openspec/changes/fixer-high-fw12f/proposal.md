# fixer-high-fw12f — H1 lint fix (`UnusedBoxWithConstraintsScope`)

## Why

The focused review `review-fw12f` (HIGH_COUNT 1, H1 only) recorded that the required five-task
gate failed solely on `:app:lintGithubDebug` with one Compose lint error:

`app/src/main/java/com/ssilencce/ui/screen/lyrics/VideoOverlayLyrics.kt:887: Error:
BoxWithConstraints scope is not used [UnusedBoxWithConstraintsScope from
androidx.compose.foundation]`

`VideoNavigationLayout` used `BoxWithConstraints` at line 876 without reading `maxWidth` or
`maxHeight`; its children only use `BoxScope` alignment (`align`, `matchParentSize`). All three
debug assemblies and the debug-signed release assembly were already green; the lint error was
the only blocker for the full five-task gate.

## What Changes

- `VideoOverlayLyrics.kt`, `VideoNavigationLayout`: replace `BoxWithConstraints(` with `Box(`.
  No behavior, geometry or semantics change.
- The `BoxWithConstraints` import stays: `SyncedNavigationLyrics` (line 534) still uses its
  constraints. No other app source, resource, string, preference, schema, build or doc file
  is changed. M1/M2/L1/L2 are explicitly out of scope.

## Decisions

- Applied the review's documented minimum fix exactly; no lint suppression or lint
  configuration change.
- No device/emulator/ADB work performed; off-device verification only (format, shared build
  gate with all three flavor compiles, own GithubDebug assembly, `:app:lintGithubDebug`).
