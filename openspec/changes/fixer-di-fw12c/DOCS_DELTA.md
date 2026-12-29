# DOCS_DELTA — fixer-di-fw12c

## Root cause

The fw12c candidate debug APK (`_integration12`, tree `6b92175e`) crashed at
every launch/component start with `java.lang.StackOverflowError` from an eager
Koin singleton cycle in `MainModule.dataModule`:

```
ExtraTagsIndex(context = androidContext(), repository = get())
  -> Repository (RealRepository)
  -> SongRepository (RealSongRepository(context, inclExclDao, extraTagsIndex = get()))
  -> ExtraTagsIndex
  -> ... repeats until StackOverflowError
```

`RealSongRepository` needs the shared `ExtraTagsIndex` snapshot for sort-name
search, while `ExtraTagsIndex` was constructed with an eager `Repository` that
it only uses inside `refreshWithSongs()`. Resolving either `PlaybackService`'s
repository or `ExtraTagsIndex` therefore recursed through Koin's singleton
factories (`MainModule.kt:398`/`422` in source).

## Fix

- `ExtraTagsIndex` now takes `repository: Lazy<Repository>` and reads
  `repository.value.allSongs()` only inside `refreshWithSongs()` (already on
  `Dispatchers.IO` under `refreshMutex`, saved cache load first). Construction
  does not resolve `Repository`.
- `MainModule.kt` registers
  `ExtraTagsIndex(context = androidContext(), repository = lazy { get<Repository>() })`.
- Cycle broken in both resolution orders: if `Repository`/`RealSongRepository`
  resolves first, `ExtraTagsIndex` constructs without resolving `Repository`;
  if `ExtraTagsIndex` resolves first (App startup / MainActivity refresh), the
  singleton is stored before `refresh()` runs, so the lazy `get<Repository>()`
  finds the already-created index when building `RealSongRepository`.
- Refresh is not recursive and does not deadlock: `RealRepository.allSongs()`
  delegates to `RealSongRepository.songs()`, which never reads
  `ExtraTagsIndex` (only `songs(query)`, `ghostSongs(query)` and
  `songsBySortMatch` read `snapshot()`). All other dataModule singletons depend
  one-way on the repository graph; no other cycle exists.
- Preserved: one shared incremental/bounded `ExtraTagsIndex`, JSON cache,
  sort-tag search, Tags UI (`refreshWithSongs()` off-main grouping), custom-tag
  writes/invalidation, all previous review fixes, flavor source-set isolation,
  Room v12. No UI/strings/version/test changes.

## docs/CODE_MAP.md

- `data/local/tags/ExtraTagsIndex.kt` — **Inputs/Dependencies:** note
  constructor is `ExtraTagsIndex(context, repository: Lazy<Repository>)`; the
  repository is resolved lazily only inside `refreshWithSongs()` (call
  `repository.value.allSongs()` on IO under `refreshMutex`) to avoid the Koin
  cycle `RealSongRepository -> ExtraTagsIndex -> Repository -> RealSongRepository`.
  `MainModule.kt` wires it as
  `ExtraTagsIndex(context = androidContext(), repository = lazy { get<Repository>() })`.
- `MainModule.kt` — **Responsibilities:** `ExtraTagsIndex` Koin single now
  receives a lazy `Repository` provider (`lazy { get<Repository>() }`), never
  an eager `get()` at construction.

## docs/FEATURES.md

- No user-facing feature changes; crash fix only. Existing Tags/sort-name
  search/custom-tag bullets remain accurate.

## docs/MISSING_FEATURES.md

- No changes required.

## docs/agents/domain.md / ADR

- No changes required beyond docs/CODE_MAP.md; ADR-086 (`ExtraTagsIndex`
  single shared index) intent is unchanged — only its Koin wiring/constructor
  is deferred to break the singleton cycle. ADR count stays 86.

## AGENTS.md (Repository Code Map)

- No condensed-map wording change required (data/local summary already names
  the shared cached `ExtraTagsIndex`); optionally note in the `data/local/`
  bullet that its `Repository` dependency is lazy (`Lazy<Repository>`) to
  avoid a Koin cycle with `RealSongRepository`.

## Decisions

- **Which side deferred:** deferred `ExtraTagsIndex -> Repository` (not
  `RealSongRepository -> ExtraTagsIndex`) because the index only needs songs
  during its off-main refresh, while every search query path needs the
  in-memory snapshot synchronously. Kept the `Repository` type and one shared
  `ExtraTagsIndex` instance with the smallest diff.
- **Verification:** formatter + shared two-slot gate on
  `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin
  :app:compilePlaystoreDebugKotlin :app:assembleGithubDebug`; no device/emulator
  used (fresh QA worker retests).
