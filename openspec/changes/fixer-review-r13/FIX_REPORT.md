# FIX_REPORT — fixer-review-r13

Scope: only review-r13 findings M1, L1, L3 and L4 in the seeded run-13 tree. No other
source, doc, version, dependency, schema, test or locale file touched; regional Spanish
files remain byte-identical. No device/emulator or runtime exercise was performed.

## M1 — `battery_background_steps` literal line breaks

**File:** `app/src/main/res/values-es/strings.xml`

Replaced the three literal line-break characters inside the value with `\n` escapes so
the value is one line, keeping `\"Pausar actividad de la app si no se usa\"`:

`1. Abre Ajustes → Aplicaciones → ssilencce.\n2. Toca Batería o Uso de batería de la app.\n3. Elige Sin restricciones o Permitir uso en segundo plano.\n4. En Android 15 y versiones posteriores, desactiva \"Pausar actividad de la app si no se usa\".`

Audit results:
- 0 literal line breaks inside any `values-es` `<string>`, plural `<item>` or
  `<string-array>` `<item>`.
- Raw `\n` escape counts match English for all 2150 resources; per-quantity plural and
  per-item array check: 106 items, 0 mismatches.
- Only `battery_background_steps` had a literal newline; `media_codec_async_queueing_summary`
  still keeps its `\n`.
- File remains CRLF; 2279 CRLF pairs.

## L1 — Spanish trailing periods

**File:** `app/src/main/res/values-es/strings.xml`

- `file_picker_not_found`: `No se encontró el selector de archivos.` → `No se encontró el selector de archivos`
- `crash_report_description`: `Añade una descripción del problema.` → `Añade una descripción del problema`

No other string changed.

## L3 — Song id overflow checked after replacement

**File:** `app/src/main/java/com/ssilencce/data/local/video/SongVideoStore.kt`

`restore` now parses the matched clip digits before any filesystem work:

```kotlin
val songIdText = match.groupValues[1]
val songId = songIdText.toLongOrNull()?.takeIf { it > 0L } ?: return false
```

Folder creation, free-space check, temp file write, clip replacement and
`removeOtherClipFiles` are unchanged for valid ids (and now reuse the parsed `Long`).
Overflowing ids (e.g. more than 19 digits) and `0` return `false` immediately with no
temp/target file written, no existing clip replaced and no `notifyChanged()`.

## L4 — System-cancelled seek could commit

**File:** `app/src/main/java/com/ssilencce/ui/screen/player/video/VideoThinSeekBar.kt`

Compose runtime confirmation (`androidx.compose.ui:ui-android:1.12.0-alpha03`, required by
material3 `1.5.0-alpha23` over BOM `2026.06.01`; bytecode identical in cached `1.12.1`):

- `MotionEventAdapter.convertToPointerInputEvent$ui` returns `null` for `ACTION_CANCEL`
  (action 3) after clearing pointer-id maps.
- `AndroidComposeView.sendMotionEvent` sees the null event and calls
  `PointerInputEventProcessor.processCancel()`.
- `HitPathTracker.processCancel()` → `NodeParent.dispatchCancel()` →
  `Node.dispatchCancel()` → `PointerInputModifierNode.onCancelPointerInput()`.
- `SuspendingPointerInputModifierNodeImpl.onCancelPointerInput()` builds synthetic
  `PointerInputChange`s with `pressed = false`, `previousPressed = lastChange.pressed`,
  `downChange = positionChange = lastChange.pressed` (`isConsumed` true when the pointer
  was down) and dispatches them on Initial/Main/Final passes.
- Normal events from `PointerInputChangeEventProducer.produce` start with
  `consumed = false`.

Change in the gesture loop: capture `released = !change.pressed` and
`cancelledBySystem = released && change.isConsumed` **before** `change.consume()`, then
commit only when `released && !cancelledBySystem && !cancelState.consumeCancel()`.
Normal release (nothing consumed it) and the "Release here to cancel" pill behave as
before; a released already-consumed change ends the preview in `finally` without
`onSeek`.

## Verification run

| Step | Result |
| --- | --- |
| `python -X utf8 openspec/changes/es-merge-r13/validate.py` | `RESULT: OK` (2150 resources; 3212 base; 3065 covered; 147 skips; regional hashes unchanged) |
| `scripts/ktlint.ps1 check` on `SongVideoStore.kt` + `VideoThinSeekBar.kt` | passed (no findings) |
| `git diff --stat` (source) | 3 files only: values-es/strings.xml, SongVideoStore.kt, VideoThinSeekBar.kt |
| Build gate (`compileGithubDebugKotlin`, `compileFdroidDebugKotlin`, `compilePlaystoreDebugKotlin`, `processGithubDebugResources`) | delegated to the coordinator full five-task gate on the integrated tree (worker scope change; no Gradle run here) |

No lint, assemble, emulator, adb, raw Gradle or dependency/version change was run. Builds
were explicitly delegated to the coordinator's integrated five-task gate, so this worker
has no compile result of its own.
