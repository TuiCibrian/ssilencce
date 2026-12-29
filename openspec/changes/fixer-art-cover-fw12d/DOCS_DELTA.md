# fixer-art-cover-fw12d — root causes, closure and doc deltas

## Root causes and exact closure

### F1 — Ghost-mode generation missing from explicit cover memory keys

- **Root cause:** `songArtworkCacheIdentity()` included tag/art-policy inputs (`folder`, `ignore`,
  `art`) but not Ghost mode. Explicit keys in Now Playing, lock screen, Compose/legacy mini players
  could hit a Coil memory-cache bitmap before `CoverProvider` re-resolved the entity and enforced
  Ghost privacy. `CoverProvider` had its own private `ghostCacheKey()` hashing only the folder list.
- **Fix:** Added shared `internal fun ghostArtworkCacheGeneration()` in `CoverArtworkRequests.kt`:
  `"g" + sha256("#{enabled bit}\u0000#{sorted GhostMode.folderPaths}").take(12)`. The identity now
  appends `:ghost=<generation>`, and `CoverProvider` uses the same helper for its disk-cache ghost
  suffix (removed the duplicate private hash, which now also includes the enabled bit). Toggling
  Ghost mode or adding/removing/renaming a hidden folder changes the generation, so previously
  cached memory bitmaps are not reused for hidden content.
- **Preserved:** `CoverProvider` still resolves visibility before serving/reading cached covers,
  still returns the fallback before cache/DB/Coil when Disable album art or effective Ghost hiding
  applies; `crispCoverArtwork()` ARGB_8888/no-hardware/no-RGB_565/no-crossfade; embedded/folder
  large-request source rules and bounded sizes; existing surface/size key prefixes unchanged.

### F2 — Cancelled partial custom-artist restore skipped signature bump/change emission

- **Root cause:** `BackupHelper.restoreBackup`'s `catch (CancellationException)` rethrew immediately,
  bypassing the `onArtistImagesRestored()` calls in the normal and error paths, although files or
  the live `custom_artist_images` prefs committed by earlier archive entries were already live.
- **Fix:** When `artistImagesRestored` is true, the cancellation catch runs
  `customArtistImageManager.onArtistImagesRestored()` inside `withContext(NonCancellable)` (which
  commits the monotonic signature invalidation for all known image/signature keys, invalidates the
  name index, notifies `Artists.EXTERNAL_CONTENT_URI` and emits `changes`/increments `revision`)
  before rethrowing the original `CancellationException`. The non-cancellation error path also runs
  the notification under `NonCancellable`; normal completion keeps its existing call. Archive paths,
  entry classification, strict prefs XML parsing/live commit/rollback and temp-file cleanup are
  unchanged; cancellation is never swallowed.
- **Preserved:** Immediate set/reset signature bump + change/revision emission and the
  `AbsMainActivityFragment`/`ArtistImageMenu`/callback fix were not modified.

### F5 — Whitespace variants produced mismatched filename vs display suffix keys

- **Root cause:** `displaySuffixKey(artistName)` normalized the name before appending `.jpeg`
  (trim/collapse/sanitize/lowercase), while `fileNameSuffixKey(fileName)` normalized the entire
  raw suffix including `.jpeg`, so `"Artist "` in a legacy `#<id>#Artist .jpeg` file yielded
  `"artist .jpeg"` instead of `"artist.jpeg"` and missed cross-ID name-index lookups.
- **Fix:** `displaySuffixKey` now computes `normalizedBaseKey(artistName.sanitize()) + ".jpeg"`;
  `fileNameSuffixKey` splits off a trailing `.jpeg` (case-insensitive) from the raw base after
  `#<id>#`, then applies the same `normalizedBaseKey` (collapse whitespace, trim, lowercase RO) and
  re-appends `.jpeg`. Trailing/leading/internal whitespace and case variants now produce exactly
  the same key on both sides. Legacy file names, `custom_artist_images` keys and backup archive
  layout are untouched (no renames).
- **Preserved:** Exact `(id, name)` flag fast path, duplicate cleanup, canonical signature bump on
  set/reset, `changes`/`revision`, `onArtistImagesRestored()` key collection (now uses the fixed
  filename key).

## Decisions

- Share the Ghost generation between `CoverProvider` and `songArtworkCacheIdentity` instead of
  adding a preference-listener Coil memory-cache clear: it guarantees privacy for every explicit
  cover key (including future callers of the helper) with no main-thread cache work and no extra
  listener; the generation includes the enabled bit plus sorted folders.
- Keep the `.q2` `CoverProvider` cache schema unchanged; only the ghost suffix generation input
  changes when Ghost mode is active (old ghost-generation files age out through the existing
  pruner). No preference, Room, string, version or dependency changes.
- Keep cancellation cleanup inside the existing cancellation catch under `NonCancellable` and
  rethrow the original cancellation unchanged; no new helper scope or swallowed exception.

## docs/CODE_MAP.md

Update the `coil/CoverArtworkRequests.kt` entry (in both the fw12d new-file entry and the
condensed list if present):

- **Responsibilities:** add `ghostArtworkCacheGeneration()` (shared deterministic hash of Ghost
  enabled state + sorted hidden folders) and include it in `songArtworkCacheIdentity(context,
  song)` as `:ghost=<generation>` so Ghost toggles/folder changes invalidate explicit cover memory
  keys.

Update notes:

- `coil/CoverProvider.kt` (in-place entry and fw12d cover-quality update) — ghost cache generation
  now comes from the shared `ghostArtworkCacheGeneration()` helper (enabled bit + sorted folder
  set), matching explicit memory-cache identities.
- `coil/CustomArtistImageManager.kt` (in-place entry and fw12d artist-images update) —
  `fileNameSuffixKey` strips the `.jpeg` suffix before normalizing the raw filename base and
  re-appends it, so legacy filenames with trailing/leading/internal whitespace or case variants
  match `displaySuffixKey` without renaming files.
- `util/BackupHelper.kt` (fw12d artist-images update) — on a cancelled partial restore where at
  least one ArtistImages entry succeeded, `onArtistImagesRestored()` runs under `NonCancellable`
  before the `CancellationException` propagates; archive compatibility unchanged.

## docs/FEATURES.md

- In the **Sharp covers** bullet's `songArtworkCacheIdentity` parenthetical, add "Ghost-mode
  enabled/folder generation" to the list of identity inputs (and note that enabling Ghost mode or
  changing ghost folders invalidates explicit cover memory keys).
- In the **Custom artist images** bullet, optionally note that the normalized display-name match
  strips the `.jpeg` filename suffix before whitespace/case normalization, so legacy names with
  leading/trailing/internal whitespace match across IDs.
- No new feature/gap; no user-facing string changes.

## docs/MISSING_FEATURES.md / AGENTS.md / docs/agents/domain.md / ADRs

- No change (bug fixes; no gap removed, no ADR/new ADR number, ADR count unchanged).

## Verification

- Format: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts\ktlint.ps1 format` on all
  four touched Kotlin files — pass.
- Shared gate with `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin
  :app:compilePlaystoreDebugKotlin` — first run hit a transient Kotlin backend
  `OutOfMemoryError` on `compilePlaystoreDebugKotlin` (github/fdroid compiled); retry passed:
  `BUILD SUCCESSFUL`, exit 0, log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\fixer-art-cover-fw12d.log`.
- Focused self-review vs `.orchestra/PATCH_BASE` (`3601a622`): only
  `coil/CoverArtworkRequests.kt`, `coil/CoverProvider.kt`,
  `coil/CustomArtistImageManager.kt`, `util/BackupHelper.kt` plus this openspec directory changed;
  `git diff --check` clean. No maintained docs, versions, tests, README, metadata, contributor
  information, non-English strings or git history touched.
- Source-only; no device/adb/emulator used.
