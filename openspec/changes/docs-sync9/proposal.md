# Proposal — docs-sync9

## Why

Run 9 integrated thirteen briefs plus their children/mergers and left only `DOCS_DELTA.md`
records. The maintained documentation (`docs/CODE_MAP.md`, `docs/FEATURES.md`,
`docs/MISSING_FEATURES.md`, `docs/agents/domain.md`, `AGENTS.md`) and the ADR set must reflect
the reconciled behavior — not the individual, sometimes superseded, worker texts — before the
run can be handed to QA.

## What changes

- Apply and reconcile the deltas for `home-profile-bar`, `queue-browse`, `lyrics-select`,
  `translate-whole`, `edit-quality`, `folders-playall`, `accent-aurora`, `ux-ime-nav`,
  `icon-semantics`, `ui-kit`, `ui-dialogs-library`, `ui-dialogs-settings` and `ux-feedback`.
- Include `ux-ime9a`, `ux-ime9b`, `merger-lyrics9`, `merger-uikit9`, `merger-ux9`,
  `merger-library9`, `merger-settings9` and `merger-feedback9`; the merged behavior wins where a
  child or merger corrects its parent.
- Add ADR-082 (queue manual order + browse without switching), ADR-083 (shared modal/sheet
  standard + IME/bottom-padding helpers) and ADR-084 (feedback/state primitives).
- Update the condensed Repository Code Map and the ADR count/references.
- Add a run-9 QA plan index and 26 standalone chunk assignments (≤5 cases/screens each), plus the
  Poco-only visual checklist. QA itself is not started here.

No app/source, version, README, metadata, contributor, test, config or git-history change.
