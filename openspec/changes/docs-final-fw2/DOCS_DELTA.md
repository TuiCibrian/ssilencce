# DOCS_DELTA — docs-final-fw2

Final docs follow-up after `fixer-residual-fw2` integration. I read its `DOCS_DELTA.md`, the
current `docs/CODE_MAP.md` queue/playlist entries and only the changed source needed to verify the
claims (`QueueScreen.kt`, `PlaylistDetailFragment.kt`, `GhostMode.kt`). No app/source change.

## Applied — `docs/CODE_MAP.md`

### `ui/screen/queue/QueueScreen.kt` — Notes (run-9 drag paragraph)

Removed the stale first-pass claim `the in-progress order uses neverEqualPolicy, so swapping
duplicate songs still relays out` and replaced it with the current responsibility:

`the in-progress order is a ReorderPreview with identity equality (reorderingQueue also keeps
neverEqualPolicy so a same-instance re-assignment invalidates), so a swap of adjacent identical
songs always produces a new preview revision even though Song.equals would keep the old rows; the preview is used only while it
belongs to the shown queue and is cleared by the shown-queue identity effect; after a drop, row
taps, the four index-based row-menu actions (pause after this song, play after current, put after current
track, remove from queue) and new handle/block drags or selection long-presses stay gated until
the published rows carry the preview's song sequence (one-shot acknowledgement effect, existing
2 s fallback), while song-keyed actions remain available; the auto-locate guard reset clears the
flag only for the epoch it captured`

The existing release-pointer drop, frozen layout, fade, swipe and IME wording is unchanged.

### `ui/screen/library/playlists/PlaylistDetailFragment.kt` — Notes

Appended:

`GhostMode.filterSongs returns a new list whenever ghost mode is active, even when it hides
nothing, so applyQuickSearch keeps the adapter on the same allSongs instance unless a song is
actually hidden; a drag then mutates the list that onPause persists. The drag stays locked
whenever ghost mode hides a song, including through the lock action.`

The leading 36 dp handle and full-order save-on-pause wording is unchanged.

### Run-9 `Updated ui/screen/queue/QueueScreen.kt` bullet

Appended:

`The residual fix-wave 2 pass makes the drag preview revision-safe for duplicate rows, scopes it
to the shown queue, gates row taps and index-based row actions until the published order catches
up and checks the auto-locate guard epoch before clearing it.`

## Not applied — `docs/FEATURES.md`

No change. The visible contract is already correct and does not change:

- Drag follows the finger and commits once; duplicate rows now actually do so.
- A shown-queue switch starts the new queue; the old preview can no longer appear under it.
- Row taps and actions still mean "this row"; the bounded gate only suppresses an action while the
  stored index still describes the pre-move order, then releases it.
- Playlist reordering persists on pause and stays unavailable while Ghost hides songs.

Documenting `ReorderPreview`, `queueIndexActionsPending` or the acknowledgement effect would be an
implementation paragraph in a feature list, which the brief forbids. The corrected shuffle
saved-order/live-view wording, `BelowCurrent` prefix, leading 36 dp width, frame-driven IME and
fade/drag docs are untouched.

## Decisions

- DR-2 keeps the report's gated-action option. There is no synchronous store read that can
  distinguish "move not applied yet" from "applied but not published"; gating index-based actions
  for the bounded window cannot play or remove a wrong row.
- Acknowledgement is song-sequence equality (`displayQueue == previewQueue`), which also covers a
  permutation of identical songs; the existing 2 s fallback is unchanged.
- No ADR, `AGENTS.md`, `docs/MISSING_FEATURES.md` or `docs/agents/domain.md` edit: this refines
  existing ADR-082/ADR-083 deliverables.

## Verification

- Source claims checked in the current tree:
  - `ReorderPreview` delegates to `List` without overriding equality, and
    `remember(displayQueue, previewQueue, queueQuery)` derives the visible rows from it.
  - `previewQueue` is scoped by `reorderQueueIdentity == shownQueueIdentity` and cleared in the
    `shownQueueIdentity` effect.
  - `queueIndexActionsPending = previewQueue != null && reorderInfo == null &&
    displayQueue != previewQueue` gates row taps, the four index-based menu entries, the handle
    drag, block drag and selection long-press; song-keyed actions stay available.
  - The acknowledgement effect clears the preview when `displayQueue == previewQueue`; the
    existing 2 s effects remain the fallback.
  - The auto-locate guard captures `queueAutoLocateGuardEpoch` and clears the flag only while the
    epoch is still current.
  - `GhostMode.filterSongs` filters (returning a new list) whenever filtering is active;
    `applyQuickSearch` keeps `allSongs` when nothing is hidden; the lock action and the normal
    apply path both check hidden songs.
- `.orchestra/build-gate.ps1`: BUILD SUCCESSFUL (exit 0), no `e:` errors.
- Focused diff reviewed with `git diff` against `.orchestra/PATCH_BASE`: only `docs/CODE_MAP.md`
  and this change folder differ. No app source, FEATURES, ADR, locale, README, metadata, version
  or test-config change.
