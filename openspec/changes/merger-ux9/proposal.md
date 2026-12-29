# merger-ux9 — merge ux-ime9b into the seeded UX work

## Why

The `merger-ux9` worktree already contains the seven wave-1 briefs, icon-semantics, ux-ime9a
(search/Back/IME) and ui-kit (shared containers). `ux-ime9b` was produced from BASE and had to
be applied on top of that seed without losing either half: its shared floating-chrome helper
had to be reconciled with ux-ime9a's search insets, and with the AuroraModal/AuroraSheet
containers that did not exist in its base.

## What Changes

- Apply `ux-ime9b.patch` with `git apply --3way`; resolve the 11 conflicted files by hand.
- Keep ux-ime9a's search origin, Back order, `SearchBackCallback`, `imeBottomInset` /
  `searchFieldBottomInset` and manifest changes.
- Adopt ux-ime9b's `FloatingChromePadding` / `floatingChromeBottomPadding()` /
  `modalBottomPadding()` / `applyImeSafeWindow()` and apply its formula to the lists and
  editors it covers.
- Extend `FloatingChromePadding` with optional IME inset/clearance so the search list padding
  is one `max(chrome, IME + field clearance + 16 dp)` rule instead of two competing paths.
- Reconcile the new containers: `AuroraSheet` applies the IME inset once at container level;
  `ProfileEditSheet`/`BackgroundColorSheet` drop their duplicate inner `imePadding()`;
  `AuroraSheetDialogFragment` resizes for the IME like `AuroraModalDialogFragment`.
- Complete the parent `ux-ime-nav` records and mark it DONE (both halves implemented).
- Preserve every imported child record and all inherited wave-1/ui-kit work.

No unrelated container migration, feedback work, Room/version/preference/string/icon change,
navigation graph change or background work.
