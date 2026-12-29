# Tasks — docs-sync-fw12d

- [x] Read .orchestra/AGENT_PROTOCOL.md, .orchestra/BRIEF.md, .orchestra/FW12D_FINAL_SCOPE.md and AGENTS.md.
- [x] Read the five source DOCS_DELTAs and QA_REPORTs plus merger/fixer artifacts:
      queue-select-shape-fw12d, queue-order-switch-fw12d, merger-queue-fw12d,
      np-cover-quality-fw12d, song-video-v2-fw12d, merger-video-fw12d, artist-image-fw12d.
- [x] Verify actual integrated source for new/changed files and behaviour (queue timeline
      binding/selection shape, cover request policy/fetcher/caches/views, song-video transform
      model/store/crop editor/lyrics/rendering/backup, artist image manager/menus/picker/
      fragment refresh/backup restore and callback limits).
- [x] `docs/CODE_MAP.md`: add fw12d section with new file entries, updated existing entries,
      in-place stale corrections and verification/evidence/limitations.
- [x] `docs/FEATURES.md`: update Unified named queues/atomic presentation, custom artist images,
      Song videos and GIFs, Sharp covers, Queue screen selection/order behaviour and
      Backup/restore.
- [x] `AGENTS.md`: update condensed Repository Code Map (core models, video store, cover/request
      policy, artist images, playback/queue, menus/resources, ADR range 087).
- [x] `docs/agents/domain.md`: ADR count 86 -> 87, range ADR-001..ADR-087, ADR-080/ADR-082
      amendments and ADR-087 summary.
- [x] Add ADR-087; amend ADR-080 and ADR-082 (run-12 fw12d).
- [x] Focused self-review of the worktree diff (only maintained docs + new ADR + this change).
- [x] Run the shared two-slot three-flavor compile gate (docs-only; no Kotlin files touched).
- [x] Write DOCS_DELTA.md and STATUS (`DONE docs-sync-fw12d`).
