# DOCS_DELTA — merger-edits-image8

This merge applies `edits-image` on top of the compile-green run-8 integration
(translation manual-first rendering, lyrics-sync speed/offset, song-video and
profile/backup work). No production docs are edited here.

## Docs consequence

- The `edits-image` `DOCS_DELTA.md` applies as written: FEATURES section 7 gains
  the image-edit entry, and CODE_MAP gains `core/model/edits/ImageEdit.kt`,
  `data/local/edits/ImageEditStore.kt`,
  `ui/component/compose/sharecard/ImageEditCard.kt`,
  `ui/screen/edits/ImageEditorViewModel.kt`,
  `ui/screen/edits/ImageEditorScreen.kt` and
  `ui/screen/edits/ImageEditorDialogFragment.kt`, plus the updated
  `MainModule.kt`, `AbsPlayerFragment.kt`, `LyricsSelectionBar.kt`,
  `InlineLyrics.kt`, `AuroraPlayerScreen.kt`, `menu_now_playing.xml` and
  `strings.xml` entries.
- CODE_MAP also gains `ui/screen/edits/ImageEditorVisibility.kt`: a small
  `StateFlow<Boolean>` that reports whether the full-screen editor is covering
  Now Playing.
- Updated CODE_MAP entry for `ui/screen/player/cover/CoverPagerFragment.kt`: its
  video host visibility now also requires `!ImageEditorVisibility.isOpen`, so the
  cover clip is released while the editor is open.
- Updated CODE_MAP entry for `ui/screen/player/cover/page/ImageFragment.kt`: the
  `SongVideoStore.revision` collector only rebinds while `videoHostVisible`, so
  a revision arriving behind the editor or lyrics cannot recreate the released
  auxiliary player.
- No ADR, no MISSING_FEATURES change and no domain.md count change: the merge
  adds no Room schema, dependency, playback, navigation or packaging decision.

## Decisions

- **Explicit editor visibility instead of resume-based suppression.** A
  `DialogFragment` leaves the underlying player fragments resumed, so
  `ImageFragment.onPause` never runs while the editor covers Now Playing.
  `ImageEditorDialogFragment` marks `ImageEditorVisibility` open in `onStart` and
  closed in `onDismiss`/`onDestroy`; `CoverPagerFragment` collects that flow and
  treats the editor as a non-visible host, which releases the auxiliary
  `SongVideoView` player rather than leaving it decoding behind the dialog. The
  `ImageFragment` revision collector also checks `videoHostVisible`, so a clip
  store change while the editor or lyrics cover the page cannot rebuild it.
- **Restore follows true Now Playing visibility.** Dismissal only republishes the
  usual host state, so the clip returns only when the panel is still expanded,
  the screen is on, and neither inline nor fullscreen lyrics cover it. The
  global signal is entry-point agnostic and therefore also covers the
  lyric-selection “Create edit” path; a dismissal back to lyrics keeps the clip
  released until those lyrics close.
- **Merge conflicts stay compositional.** `MainModule.kt` keeps the existing
  profile/translation stores and ViewModels and adds `ImageEditStore` plus the
  parameterised `ImageEditorViewModel` factory. `AbsPlayerFragment.kt` keeps the
  song-video set/remove visibility and Instagram/profile/lyrics actions and adds
  the Create edit visibility plus `ImageEditorDialogFragment.show` handler.
- **Feature defaults are unchanged by the merge**: the editor opens only on
  demand, song videos and their lifecycle switches keep their prior defaults,
  and translation stays manual-first with the sync speed/offset controls intact.

## Verification

- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1`
  → BUILD SUCCESSFUL after the merge and the visibility glue.
