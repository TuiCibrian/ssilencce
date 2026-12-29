# DOCS_DELTA — fixer-review-r13

## Doc statement changes

None. The four fixes are review-hardening and translation corrections; no maintained doc
statement in `docs/CODE_MAP.md`, `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`,
`AGENTS.md`, `docs/agents/domain.md` or an ADR becomes inaccurate. No ADR is required.

## Decisions

- **M1:** `battery_background_steps` now stores the four steps in one line with `\n`
  escapes and keeps the escaped quotes around "Pausar actividad de la app si no se usa",
  matching the English resource. A raw and XML-parsed audit of all 2150 `values-es`
  resources (including every plural quantity and each of the 106 plural/array items) found
  zero remaining literal line breaks inside strings/plural items/array items and zero `\n`
  count mismatches against the English values. `values-es-rES`/`values-es-rUS` remain
  byte-identical (`4b04e449…9824` / `89bb79b1…3bca`).
- **L1:** Only the two reported Spanish strings lost their trailing period; English
  already had none.
- **L3:** `SongVideoStore.restore` parses the regex digits with
  `toLongOrNull()?.takeIf { it > 0L }` immediately after name matching, before folder
  creation, free-space checks, temp-file writes or clip replacement. Overflowing (more
  than 19 digits) and `0` ids return `false` with no file written and no `notifyChanged`.
  Valid ids keep their original textual filename and behavior.
- **L4:** Confirmed in the Compose UI version resolved by the project
  (`androidx.compose.ui:ui-android:1.12.0-alpha03`, required by material3
  `1.5.0-alpha23` over BOM `2026.06.01`; identical bytecode in cached `1.12.1`):
  Android `ACTION_CANCEL` → `MotionEventAdapter.convertToPointerInputEvent$ui` clears id
  maps and returns null → `AndroidComposeView.sendMotionEvent` calls
  `PointerInputEventProcessor.processCancel()` → `HitPathTracker.processCancel()` →
  `Node.dispatchCancel()` → `SuspendingPointerInputModifierNodeImpl.onCancelPointerInput()`
  builds synthetic `PointerInputChange`s with `pressed = false`,
  `previousPressed = lastChange.pressed`, and `downChange = positionChange =
  lastChange.pressed` (so `isConsumed` is true when a pointer was down) and dispatches
  them through Initial/Main/Final. `VideoThinSeekBar` captures `change.isConsumed` before
  calling `change.consume()` and treats `!change.pressed && wasConsumed` as a cancel: no
  `onSeek`, preview cleared in `finally`. A normal release is constructed unconsumed
  (`PICEventProducer` passes `consumed = false`); no parent consumes it, so it commits as
  before, and the release-to-cancel pill is still checked via
  `cancelState.consumeCancel()`.
