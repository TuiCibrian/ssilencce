# DOCS_DELTA — queue-select-shape-fw12d

## Root cause

- `QueueScreen.kt` computed the row corner radius conditionally: Aurora non-current rows (including
  selected rows) used `0.dp`, Aurora current rows used `12.dp`, and classic current playing rows
  used `50.dp`; only the Aurora current row also carried the outer `6/6/4 dp` inset. Selecting a
  non-current row therefore produced a square edge-to-edge surface (and adding that inset on
  selection would have changed row height). The selected border branch also replaced the playing
  row's distinct stroke, so a selected playing row was indistinguishable from other selected rows.
- `res/drawable/rect_selector_strong.xml` (used by song, playlist-action and card legacy layouts)
  had no rounded corners, unlike `rect_selector.xml` used by album/playlist/artist/grid adapters.
- Selection mode was gated to `viewingActiveQueue`, so switching to a shown non-active saved queue
  kept stale selected keys but hid the selection bar and left rows styled inconsistently.

## Decisions

- Queue selection mode (long-press, tap toggle, Select all, Cancel, count bar) is also available
  while a non-active saved queue is shown in place; block drag remains limited to the active
  playback queue per ADR-082. The move hint is only shown in the active queue, and switching the
  shown queue clears the previous selection.
- Queue Compose rows use `AuroraDesign.cornerRadius` (the Customize UI corner radius) for every
  row state in all appearances, and all non-compact rows share the same outer inset/margins
  (`horizontal 6 dp`, `top 6 dp`, `bottom 4 dp`) so selection never changes row height.
- Legacy XML selection drawables cannot read the Compose corner-radius state; `rect_selector_strong`
  now uses the same static `@dimen/m3_card_corner_radius` corners as `rect_selector`.

## docs/FEATURES.md — replace inside the **Queue screen** bullet

Replace:
"Queue multi-selection is keyed by `QueueSong.key`: long-press enters selection, tap toggles, Select all/Cancel are explicit, and at least two selected rows can be dragged as one block."

With:
"Queue multi-selection is keyed by `QueueSong.key`: long-press enters selection, tap toggles, Select all/Cancel are explicit, and at least two selected rows can be dragged as one block in the active playback queue. Selection mode also works on a shown non-active saved queue (tap toggle, Select all, Cancel) with the same selected-row styling, while block drag stays active-queue only; switching the shown queue clears the selection. Every queue row uses the Customize UI corner radius (`AuroraDesign.cornerRadius`) and the same outer inset/margins in light/dark/AMOLED and Aurora; every selected row shares the same rounded selected background and height, and a selected row that is also the currently playing row keeps a full-accent 2 dp stroke (other selected rows use the 1 dp 60 % accent stroke). Legacy song/playlist-action/card selection rows use the same rounded `rect_selector_strong` corners as album/playlist/artist/grid selectors."

## docs/CODE_MAP.md — update `ui/screen/queue/QueueScreen.kt`

- Update the responsibilities/notes sentence about selection and row shapes: add that row corner
  radius uses `AuroraDesign.cornerRadius` and every non-compact row shares the `horizontal 6 dp`,
  `top 6 dp`, `bottom 4 dp` outer padding, so selected rows match the playing row surface without
  height jumps; selected rows share the selected background and a selected current row keeps a
  2 dp `primary` stroke; selection mode is enabled for a shown non-active saved queue (block drag
  gated to `viewingActiveQueue`), and the shown-queue change clears `selectedKeys`; the selection
  bar uses `AuroraDesign.cornerRadius` and hides its move hint in a saved queue.
- Add to the `res/` summary: `rect_selector_strong.xml` now uses `@dimen/m3_card_corner_radius`
  corners on its mask and activated shape, matching `rect_selector.xml` for song/card adapters.

## docs/architecture/ADR-082-queue-manual-order-and-browse.md — optional clarification in Decision

"Multi-select block drag remains an active-playback-queue feature; simple selection mode (long-press, tap toggle, Select all, Cancel) and the shared selected-row styling are available on a shown saved queue without activating it, and switching the shown queue clears the selection."

## docs/FEATURES.md / docs/MISSING_FEATURES.md / AGENTS.md / docs/agents/domain.md

- No new user-facing feature by name beyond the **Queue screen** bullet update above; no
  MISSING_FEATURES gap is closed; no AGENTS.md or domain.md change; no new ADR.

## Verification

- `scripts/ktlint.ps1 format app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt` — pass.
- Shared two-slot gate `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin :app:compilePlaystoreDebugKotlin` — BUILD SUCCESSFUL (github executed, fdroid/playstore up-to-date; first attempt hit a transient Kotlin heap OOM before retry passed).
- No device lease used (brief has no emulator permission); source/compile verification only.
