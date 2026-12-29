# DOCS_DELTA — run 7b final docs-sync

## Scope

Applied the final `DOCS_DELTA.md` of all eight integrated briefs (queue-unify, profile,
glass-circles, search-keyboard, randomize-icon, play-all-header, shuffle-inplace, play-again),
including the integrated fixers and the later source-contract corrections. Documentation only:
no production source, Gradle/build file, version, README, metadata, contributor data, translation,
Room schema or test configuration was edited. No commit, branch, history or device operation was
performed. No screenshot/PNG was added to the patch.

## Documents touched

- `docs/CODE_MAP.md` — added per-file entries for every new run-7b production source
  (`QueueSameSourceBehavior`, `QueueOpenAccepted`, `PlayAllMode`, `UserProfile`, the profile
  entity/DAO/store and UI, `PlayAgainStore`, `LegacyPlayingQueueMigration`, the H3 header/binding/
  adapter/playback helper, `ScheduledRepeatIndicators`, `ProfileAvatar`) and the two new resources;
  updated the database (v11/`MIGRATION_10_11`), queue source/persistence/service/VM/provider,
  shuffle manager/sheet, library lists/details, queue/lock-screen/Aurora player labels, backup/
  restore, MainModule, widget/notification icons, search, Preferences and resource entries. Added a
  `2026-11 run7b additions and integration updates` section and corrected the historical run-7
  inline-lyrics/randomize references to the final behavior.
- `docs/FEATURES.md` — unified named queues (Replace/Merge, preserve rule, Add/Play next, MRU
  deletion, migration), in-place special shuffle, the H3 library play-all header, the five-pip
  randomize die, 56 dp Aurora floating circles, scheduled Play again/repeat chip, local profile,
  setup/Home/lyrics/backup integration, search keyboard removal, queue names/labels and the
  twelve-type backup picker.
- `docs/MISSING_FEATURES.md` — §13 queue comparison now describes unified per-source named queues
  and the Replace/Merge setting; no other gap was removed or invented.
- `AGENTS.md` — Room v11/14 entities/12 DAOs, `data/local/profile`, `UserProfile`, `PlayAgainStore`,
  `LegacyPlayingQueueMigration`, unified queue binding/Play again, profile/backup/preferences,
  `PlayAllHeaderAdapter`/H3 header, profile/play-again composables, 56 dp token, randomize die,
  active queue names, Home avatar/local profile, ADR range ADR-001…ADR-077.
- `docs/agents/domain.md` — 77 ADRs (ADR-001…ADR-077), ADR-076/ADR-077 chain, ADR-041/ADR-071
  superseded playing-queue/same-name notes.
- `docs/architecture/ADR-041-named-queues-and-queue-search.md` — status note: separate
  playing-queue/named-snapshot model superseded by ADR-076; storage/switch/search/limits stay.
- `docs/architecture/ADR-071-automatic-source-named-queues.md` — status note: same-name
  replacement/separate playing queue superseded by ADR-076; source map, playlist sync, cap/LRU,
  `playOnLoad`/`startPlaying` and chain stay.
- `docs/architecture/ADR-076-unified-named-queues.md` (new) — one active named queue; source-key
  Replace/Merge; current-playing-item preserve; every MediaSession entry binds; Add/Play next
  block rules; MRU deletion; idempotent legacy migration; in-place special shuffle; accepted-
  request contract for typed play-all modes; queue-local Play again counters; no Room schema change.
- `docs/architecture/ADR-077-local-user-profile.md` (new) — Room v11 `user_profile`,
  `MIGRATION_10_11`, internal 512 px avatar file, optional setup step, PF1 screen, statistics
  derivation, pinned lyric and profile backup. ADR-077 is the sole owner of the v11 schema bump.
- `openspec/changes/docs-sync/STATUS` — `DONE docs-sync`.
- `openspec/changes/docs-sync/DOCS_DELTA.md` — this report. Historical `REPORT.md`/`completion.md`
  in the same directory were preserved.

## Important decisions

- **Queue model:** exactly one playback queue, always a named queue; `QueueEntity` is only the
  live timeline snapshot. `QueueSource.key` (type + id/identifier) drives same-source matching;
  Replace is the default and always rebuilds from current source content, Merge appends missing
  songs. The currently playing media id, not the tapped song, decides preserve vs. requested-song
  start. No unnamed queue fallback; a refused creation leaves the previous queue/timeline intact.
- **Accepted-request contract:** `QueueOpenAccepted(queueId, sourceKey)` and the optional
  `onQueueAccepted` callback fire only after the request actually applied the queue and is still
  newest; H3 Off/Shuffle/Randomize applies its typed `SET_SHUFFLE_STATE` only after that and while
  the accepted queue is still active.
- **Final correction:** ADR-076's Consequences wording now states that the requested song starts
  only when the currently playing item is absent from the resulting queue; a different tapped
  song is never a preserve signal. This matches the Decision and the user contract.
- **Shuffle:** special shuffle modes only permute the active queue in place; the playing item stays
  first with its identity/playhead/intent, shuffle/randomize is turned off, and the order is
  persisted. No queue is created, replaced or switched.
- **Play again:** queue-local `queueId + mediaId` counters in a JSON preference, max 99, consumed
  once at a real end (auto/repeat/queue end), explicit stops win, Cast does not consume, backup
  carries them; no Room schema change.
- **Profile:** Room v11 and `MIGRATION_10_11` belong only to this brief; the avatar is an internal
  file, not a DB blob. The optional setup step, Home avatar and PF1 screen share the same local
  store. Profile backup entries restore independently and tolerate older archives.
- **Presentation:** final 56 dp `AuroraDesign.floatingCircleSize` token (dimen mirror for Views);
  five-pip rounded-square die for Randomize, crossed arrows stay Shuffle off/on; H3 header replaces
  the floating shuffle FAB and detail play/shuffle buttons, with per-screen Off/Shuffle/Randomize
  saved mode; no keyboard action button (the English `keyboard` key is retained for existing
  translations).

## Consistency review

One focused pass over the final docs diff: all 20 new production sources and both new resources
are named in `docs/CODE_MAP.md`; the ADR directory count is 77 and `docs/agents/domain.md` matches;
no stale "Playing queue" UI/row/model claim remains (only the historical supersede/removal notes);
the final 56 dp token, five-pip die, H3 per-screen modes, in-place shuffle, Play again and local
profile are described consistently in `FEATURES.md`, `CODE_MAP.md` and `AGENTS.md`; no
`MUSICOLET_FEATURES.md`, README, metadata, translation, version or Gradle/source file was edited
by this worker.

## Unresolved limits / notes

- Docs are source-verified only. No compile, lint, emulator or device gate was run by this worker;
  the parent runs the full gate after DONE. The eight briefs report DONE and compile-green; lint8
  may run separately.
- The `UnstableApi` opt-in annotations reported by lint8 in `LegacyPlayingQueueMigration.kt` and
  `MainModule.kt` are mechanical and are owned by fixer-lint8-optin; this docs worker made no
  source edit for them.
- Runtime behavior of queue unification, H3 headers, in-place shuffle, scheduled repeats, the
  profile screen/setup step, 56 dp circles, the die glyph and search keyboard removal remains
  pending the parent's/QA worker's device pass.
- `docs/MUSICOLET_FEATURES.md` was not edited; historical run sections and old completion/report
  files were preserved.
