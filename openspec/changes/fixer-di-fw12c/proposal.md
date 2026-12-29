# fixer-di-fw12c

## Why

The fw12c integrated candidate debug APK crashes deterministically at every
launch (and at media-button/`PlaybackService`/widget-receiver process start)
with `java.lang.StackOverflowError` from a Koin circular dependency
(`QA-FGS-initial.md`, `evidence/case1-logcat.txt`):

- `MainModule.dataModule` registered
  `ExtraTagsIndex(context = androidContext(), repository = get())`.
- Resolving `Repository` (`RealRepository`) resolves `SongRepository`
  (`RealSongRepository(context, inclExclDao, extraTagsIndex = get())`).
- Resolving `ExtraTagsIndex` resolves `Repository` again, recursing in Koin's
  singleton factories until the stack overflows. The app cannot reach any UI,
  playback service, media session or notification.

`ExtraTagsIndex` only needs the repository's song list inside
`refreshWithSongs()` (already on `Dispatchers.IO` under `refreshMutex`), never
during construction.

## What Changes

- `ExtraTagsIndex` takes `repository: Lazy<Repository>` and resolves it only
  inside `refreshWithSongs()` (`repository.value.allSongs()`); the index
  itself, its cache, snapshot, invalidation and refresh behavior are
  unchanged.
- `MainModule` supplies `repository = lazy { get<Repository>() }`, so
  constructing either `ExtraTagsIndex` or `RealSongRepository` no longer
  resolves the other eagerly. The first `refresh()` resolves the shared
  `Repository` lazily on IO after `ExtraTagsIndex` is already created.
- Resolution/refresh chain checked: `RealSongRepository.songs()` (called by
  `RealRepository.allSongs()`) does not touch `ExtraTagsIndex`, so refresh
  does not recurse or re-enter `refreshMutex`; no other dataModule singleton
  cycle exists. Room stays v12, all flavors stay isolated, one shared index
  preserved.
