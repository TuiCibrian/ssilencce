# DOCS_DELTA — docs-sync-fixers (post-fixers, run 7b)

## Scope

Docs-only reconciliation after `fixer-profile-avatar` (integrated bounds fix plus photo/identity
error split), `fixer-avatar-finalize` (best-effort MIME lookup) and `fixer-queue-title` (observed
active named-queue binding). No source, build, Gradle, version, README, metadata, translation, Room
schema or ADR-number change. No build, device or runtime attempt was made. The earlier run-7b
docs-sync report and the original worker incident notes were preserved.

## Documents touched

- `docs/CODE_MAP.md` — `UserProfileStore` documents the expected-null `inJustDecodeBounds` pass,
  explicit source-stream/bounds validation, reopened sampled decode and branch diagnostics;
  `ProfileViewModel` documents separate identity/photo results and messages; `PlayerViewModel`
  documents the `ACTIVE_NAMED_QUEUE_ID` listener/flow; `QueueScreen` notes the live-derived
  title/manager/scheduled-repeat state. No new production file was added by these fixers, so no
  new map entry was needed.
- `docs/FEATURES.md` — unified named queues: a service-driven chain refreshes a visible queue title,
  manager active row, rename/remove targets and scheduled-repeat badges without recreation. Local
  profile: photo import validates the opened stream/bounds, ignores the expected bounds-only null,
  reopens for the sampled decode, reports photo failures separately and keeps the previous avatar.
  Backup/restore: enumerated the twelve content types (Settings, Playlists, Favorites, Play counts,
  Queues, Per-file settings, Per-song speed and pitch, Now Playing background colors, Profile,
  Synced lyrics, Song notes & bookmarks, Artist images).
- `AGENTS.md` — condensed profile line (bounds-validated/reopened avatar, separate save failures),
  player line (observed active binding) and backup line (twelve-type restore picker).
- `docs/architecture/ADR-076-unified-named-queues.md` — the authoritative active binding is
  observed, not snapshotted, so service and ViewModel writes converge for titles/counters.
- `docs/architecture/ADR-077-local-user-profile.md` — expected bounds-only null, reopened sampled
  decode, no replacement on failure and separate photo/identity results.
- `openspec/changes/fixer-profile-avatar/{proposal.md,tasks.md,DOCS_DELTA.md,STATUS}` — corrected
  the "saveAvatar unchanged"/"diagnostics only" claims; preserved the PARTIAL/incident history and
  added the static root-cause correction. Runtime P1A/B remains pending.
- `openspec/changes/fixer-queue-title/DOCS_DELTA.md` — replaced "Doc updates: None" with the actual
  docs impact; Q8/Q9 runtime remains QA-owned.
- `openspec/changes/fixer-avatar-finalize/DOCS_DELTA.md` — scoped its "CODE_MAP no change" note to
  the MIME follow-up and pointed to the documented bounds fix.
- `openspec/changes/docs-sync-fixers/STATUS` — `DONE docs-sync-fixers`.
- `openspec/changes/docs-sync-fixers/DOCS_DELTA.md` — this report.

## Important decisions

- **Avatar root cause is static and concrete:** the original code treated the documented null from
  `BitmapFactory.decodeStream` with `inJustDecodeBounds = true` as a failure because Kotlin `use`
  returns the block result; the integrated explicit stream check with an ignored bounds return is a
  functional fix, not only logging. Error reporting remains separately split for photo and
  identity. The corrupt PNG is an intentional diagnostic failure branch and is not the phone cause.
- **Queue title:** `ACTIVE_NAMED_QUEUE_ID` remains the single authoritative binding. The existing
  lifecycle-bound preference listener mirrors service and ViewModel writes into
  `activeNamedQueueIdFlow`, so a visible queue title, manager row, rename/remove target and
  scheduled-repeat counter follow a service-driven chain without activity recreation.
- **Restore count:** the source enum has twelve `BackupContent` entries and the picker maps every
  entry. The prior "twelve" was correct. The MIG3 UI dump
  (`runtime/verify/results/run7b/chunk-mig/mig3-restore-types.xml`) shows eleven visible rows in a
  scrollable RecyclerView; `Artist images` is the twelfth, below the visible bounds. No stale docs
  count was found, no count was changed, and no source was changed to match docs.
- **Truth boundary:** no physical POCO execution, no runtime A/B PASS and no Q8/Q9 PASS are claimed.
  Fresh QA owns P1A/B, the final Debug/signed-Release profile pass and the queue-title runtime case
  after Gate 2. Recovery QA owns the AVD and data-only recovery.

## Consistency review

One bounded pass over the edited docs and the three fixer deltas: the avatar path is described as
bounds-validate, reopen/decode, crop/compress/store in CODE_MAP/FEATURES/ADR-077; the queue observer
is described consistently in CODE_MAP/FEATURES/AGENTS/ADR-076; the backup picker enumerates exactly
the twelve enum entries; historical PARTIAL/incident statements remain labeled and preserved; no
runtime PASS is claimed; ADR count stays 77 and no new schema/version/README/metadata/translation
change was made.

## Unresolved limits

- Runtime P1A/B (baseline valid-photo FAIL versus integrated fixed PASS) is pending and QA-owned;
  physical POCO execution was not observed. The final profile Debug + signed-Release pass and Q8/Q9
  remain QA-owned.
- The original worker's PARTIAL history (Debug/signed-Release non-reproduction, corrupt-PNG branch
  evidence, identity-fault and document-provider limits, pending Debug large/corrupt, setup wizard
  and post-relaunch visual) is preserved in the `fixer-profile-avatar` notes.
- No build, lint, device, emulator or runtime verification was run by this docs worker.
