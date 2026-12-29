# empty-icon-fw2 tasks

- [x] Locate every empty-state surface: shared View `AuroraEmptyStateView`, Compose
  `AuroraEmptyState`/`EmptyView`, and their XML hosts (`fragment_search`, `fragment_main_recycler`,
  `home_content`, `fragment_detail_list`, `fragment_playlist_detail`, `item_playlist_empty`).
- [x] Fix the View glyph placement with explicit `FrameLayout.LayoutParams(..., Gravity.CENTER)`.
- [x] Harden the Compose circle as an explicit square `Box` with centre alignment.
- [x] Sweep other empty states that draw their own circle: none found (profile/queue/dialog empty
  states are cards or plain text; Ghost, Setup and About draw centred icon rows).
- [x] Compile gate green.
- [x] Focused diff self-review + DOCS_DELTA.
