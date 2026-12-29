# DOCS_DELTA — folders-title-fixed (run 9 fix wave)

Apply these to the docs after merging. Do not copy this file itself into the docs.

## docs/FEATURES.md

In the **Hierarchical folder browsing** bullet (section 4), replace the sentence that begins
"The fixed Aurora header names the current folder level…" with:

- The fixed Aurora header names the current folder level (the root folder name such as "Music" or
  "Folders" at a multi-root virtual root) exactly once; its breadcrumb keeps only the parent levels.
  The native app bar is pinned and any saved offset is cleared on view creation, so neither the
  folder name nor the breadcrumb moves while the list scrolls under them. The same fixed title is
  used by the flat-mode folder detail: in Aurora its large collapsing header title is removed and the
  folder name stays in the pinned toolbar, so opening a folder, scrolling it and going Back to the
  parent never rolls the title row away.

No other `docs/FEATURES.md` bullet changes.

## docs/MISSING_FEATURES.md

No bullet is added or removed.

## docs/CODE_MAP.md

Update these existing entries:

- `ui/screen/library/folders/FoldersListFragment.kt`
  - **Responsibilities additions:** pins every app-bar child to `SCROLL_FLAG_NO_SCROLL` and clears
    any residual app-bar offset when the breadcrumb bar is installed (Aurora), so the current folder
    title and ancestor breadcrumbs stay fixed above the scrolling list.

- `ui/screen/library/folders/FolderDetailFragment.kt`
  - **Responsibilities additions:** in Aurora the folder name is the fixed `MaterialToolbar` title;
    the `CollapsingToolbarLayout` title and the large `R.id.title` copy are disabled/hidden so the
    play-all header can still collapse without leaving a second, scrolling folder title. Legacy
    appearance keeps the previous collapsing title.

- `ui/theme/AuroraHeaderScroll.kt`
  - **Responsibilities additions:** reads `R.id.aurora_keep_title_visible` on every apply pass (not
    once when the scroll treatment is installed), so a screen that applies the tag after the
    activity-wide styling still gets the non-fading fixed title.

## AGENTS.md

In the condensed Repository Code Map line for `ui/screen/ — Screens` / `library/`, the
`folders/` clause can add: "the current folder title/breadcrumb is pinned in the header in both the
hierarchical list and the Aurora flat detail". In the `ui/theme/` clause for `AuroraHeaderScroll.kt`,
the `aurora_keep_title_visible` mention can note that it is re-read on every scroll pass.

## Decisions

- The seeded `folders-playall` change already added the Aurora toolbar level name,
  `aurora_keep_title_visible` and ancestor-only breadcrumbs. This change keeps that behavior and
  fixes the two remaining failure modes: the keep tag was captured once at style time (a late tag
  set left the title fading/translating), and the flat-mode folder detail still drew a large
  collapsing copy of the folder name inside the scrolling header.
- Legacy (non-Aurora) headers keep their previous collapsing folder-detail title and "Folders" +
  full-path breadcrumb; only the floating Aurora header is pinned. No preference, Room schema,
  string, version or test change.
