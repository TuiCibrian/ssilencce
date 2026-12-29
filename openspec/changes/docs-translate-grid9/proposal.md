# Proposal — docs-translate-grid9

## Why

`fixer-translate9c` and `fixer-grid-scroll9` landed after `docs-fixwave-final9`. The maintained
automatic-translation text still describes the removed numeric-marker order/±1 realignment, and the
quick-search-scroll entry does not record the item top margin now subtracted from the anchor.
`QA_FIX_2.md` case 5 also still says there is no mini player inside the queue, contradicting the
saved `fix-2/lists-c` evidence.

## What changes

- Condense the automatic-translation docs to the current opaque-id, strict-identity behavior with
  bounded source-subset repair; no order or neighbour copy.
- Add the generic margin-aware padded anchor to the `QuickSearchScrollMemory`/`QuickSearchSupport`
  entries, without fixture-specific pixel values.
- Correct the queue case-5 geometry note to the field + mini-player stack above the docked IME.
- Keep old reports/findings, USER CHECKS screenshots and the export helper unchanged.

No app/source, device, version, test, README, metadata, integration or history change. No ADR and no
runtime PASS claim.
