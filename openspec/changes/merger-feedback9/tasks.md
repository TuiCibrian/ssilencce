# merger-feedback9 tasks

- [x] Read AGENTS.md, AGENT_PROTOCOL.md, the run-9 backlog and the imported ux-feedback records
- [x] Confirm the seed index tree matches the patch base (`2bd139d1`) and preserve all other briefs
- [x] Apply `patches/ux-feedback.patch` with `git apply --3way`
- [x] Resolve the ten conflicted files, keeping the integrated AuroraModal/AuroraSheet bridges
- [x] Keep feedback routing: Aurora snackbar host, DialogFragment window host, Toast fallback
- [x] Keep Undo actions: playlist removal, saved-queue deletion, pinned lyric removal, queue swipe
- [x] Reconcile `feedbackBottomInsetPx()` with `FloatingChromePadding` and `floatingChromeMargin`
- [x] Keep shared `AuroraLoadingIndicator` / `AuroraEmptyState` / `AuroraEmptyStateView`
- [x] Complete the remaining Compose loading sweep in the four migrated library/settings dialogs
- [x] Keep 48 dp icon-button and drag-handle changes, descriptions and shared row heights
- [x] Preserve search IME/Back/origin, semantic icons, `FloatingChromePadding` and queue invariants
- [x] Compile gate green after the merge and after the focused corrections
- [x] One focused diff self-review; write merger DOCS_DELTA and STATUS
