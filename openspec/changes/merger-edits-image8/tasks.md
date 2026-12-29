# merger-edits-image8 checklist

- [x] Apply `orchestra/patches/edits-image.patch` with `git apply --3way --whitespace=nowarn`.
- [x] Resolve `MainModule.kt`: keep profile/translation DI and add `ImageEditStore` plus the parameterised `ImageEditorViewModel` factory.
- [x] Resolve `AbsPlayerFragment.kt`: keep song-video set/remove, Instagram and lyrics actions and add Create edit visibility plus `ImageEditorDialogFragment.show`.
- [x] Preserve the 17-file edits-image contribution (13 production files + 4 openspec files).
- [x] Preserve translation manual-first rendering, lyrics-sync speed/offset, file-backed song videos with cover shape/lifecycle, and the four backup extras with full pinned lyrics and independent profile photo.
- [x] Add editor/video visibility glue: `ImageEditorVisibility` + `CoverPagerFragment` host gate release the auxiliary clip while the full-screen editor covers Now Playing (both entry points) and restore only when the panel is truly visible; `ImageFragment` does not rebuild a clip while hidden.
- [x] Compile via `.orchestra/build-gate.ps1` until green.
- [x] Focused diff against checkpoint `62f259891e0bc067e721feceb320debd82306966`; no unrelated production edits.
- [x] Stage all changes with `git add -A`.
- [x] Write `DOCS_DELTA.md`; production docs untouched.
