# ux-feedback tasks

- [x] Inventory existing feedback, loading, empty and touch-target code before editing
- [x] `AuroraFeedback` controller + Aurora snackbar host above bottom chrome
- [x] Route `Context.showToast`/`Fragment.showToast` through the shared host; keep Toast for background
- [x] Undo: queue swipe (shared host), playlist removal, saved-queue deletion, pinned lyric removal
- [x] `AuroraLoadingIndicator` and one shared loading style
- [x] `AuroraEmptyState` (Compose) + `AuroraEmptyStateView` (View/XML)
- [x] Replace list/detail/search/playlist empty labels with the shared empty view
- [x] Migrate main Compose loading surfaces to the shared indicator
- [x] `AuroraIconButton` with 48 dp hit target + required content description
- [x] Apply 48 dp targets to audited icon controls and drag handles
- [x] Sweep repeated chrome findings and fixes; record in DOCS_DELTA
- [x] Compile gate green
- [x] Focused diff self-review