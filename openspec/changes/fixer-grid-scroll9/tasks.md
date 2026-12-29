# fixer-grid-scroll9 tasks

- [x] Diagnose the +5 px per cycle restore drift (R9-F2-3): grid card root margin vs. the
      `scrollToPositionWithOffset` anchor coordinate.
- [x] Save the origin as the decorated start including the item's top margin, relative to the
      RecyclerView's padded content start.
- [x] Preserve the Songs exact origin, the padded Aurora header offset and the Folders/other
      `AbsRecyclerViewFragment` list behavior (zero-margin rows keep the same value).
- [x] Keep the anchor position, posted restore, grid spans and play-all-header adapter unchanged.
- [x] Compile gate green (`.orchestra/build-gate.ps1`, `:app:compileGithubDebugKotlin`).
- [x] Focused self-review of the diff against `.orchestra/PATCH_BASE`.
