# Tasks — fixer-review-fw2

- [x] Verify QS-1..QS-5/PH-1 still exist in the current integrated tree (queue switch, drag
      merger, IME, empty icon, playlist handle).
- [x] QS-1: below-current ordered prefix seeded with the mapped restored/tapped row; row-zero
      anchor kept for AllSongs; no change to saved order, tapped index, Play Again counters or
      same-source Replace/Merge.
- [x] QS-1 source-level validation (no device, no test configuration): `ImprovedShuffleOrder`
      with `keepPrefix=true` calls `calculateListWithOrderedPrefix(firstIndex, length)`, which
      emits `0..firstIndex` in timeline order and only shuffles the rest; `setMediaItems` keeps
      `startIndex` as the current row and does not rotate the timeline.
- [x] QS-2: per-switch/activation epoch restarts the bounded 1.2 s auto-locate guard.
- [x] QS-3: `hasSeenShownQueueIdentity` initialization flag; `null` remains a valid identity.
- [x] QS-4: synchronous identity-change gate on `animateItem` placement; stale edit hold cleared
      on a shown-queue change; drag/swipe/IME invariants preserved.
- [x] QS-5 / PH-1: exact documentation corrections written in `DOCS_DELTA.md`.
- [x] Compile gate `.orchestra/build-gate.ps1` green.
- [x] Touched-file ktlint (`scripts/ktlint.ps1 check`) green.
- [x] Focused self-review against `.orchestra/PATCH_BASE`; no unrelated edits.
