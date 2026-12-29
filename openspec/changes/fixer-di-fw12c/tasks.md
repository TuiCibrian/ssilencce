# Tasks — fixer-di-fw12c

- [x] Confirm root cause from `QA-FGS-initial.md` and `MainModule.kt`:
  `ExtraTagsIndex -> Repository -> RealSongRepository -> ExtraTagsIndex`
  eager Koin singleton cycle causes `StackOverflowError` at every launch.
- [x] Make `ExtraTagsIndex`'s `Repository` dependency lazy (`Lazy<Repository>`),
  resolved only inside `refreshWithSongs()` on IO under `refreshMutex`.
- [x] Register `ExtraTagsIndex` in `MainModule.kt` with
  `repository = lazy { get<Repository>() }`.
- [x] Audit the full DI resolution and refresh paths (App startup and
  MediaStore observer, MainActivity first-create, TagsViewModel,
  TagEditorViewModel/BatchTagEditorViewModel, search snapshot reads) and the
  remaining `dataModule` singletons for other cycles/recursion/deadlock; none
  found. `RealSongRepository.songs()` never reads the index so refresh cannot
  re-enter itself or deadlock on `refreshMutex`.
- [x] Format touched Kotlin files with `scripts/ktlint.ps1` (format + check
  clean).
- [x] Run the shared two-slot build gate with
  `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin
  :app:compilePlaystoreDebugKotlin :app:assembleGithubDebug` (exit 0; first
  attempt hit a Kotlin daemon `OutOfMemoryError`, retry succeeded).
- [x] Self-review the diff against the inherited tree and write DOCS_DELTA /
  STATUS.
