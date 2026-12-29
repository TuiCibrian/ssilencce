# Proposal — review-fw12d

## Why

The fw12d wave (queue selection shape, queue order switch, Now Playing cover quality, song video v2,
artist images, plus mergers/fixers/docs) needs one focused security / performance / accessibility /
code-review pass before final QA. The review must verify the full wave delta against baseline
`a8acb126d86efb0cf90bb9bb35bb9aadead87ca6` without changing source, playback semantics, or operating
a device.

## What Changes

- Inspect the complete wave delta (56 files under `app/src`, plus resource/menu/string and
  openspec/docs files) against the five briefs and merger/fixer deltas.
- Apply the code-security, compose-performance-audit, android-accessibility and code-review skills
  directly (no subagents, per protocol).
- Produce `REVIEW.md` with explicit PASS/FAIL, concrete file/line/trigger/impact/smallest-fix
  blockers, and actionable findings.
- Make no source, resource, docs, build, version, schema or test changes and use no device.
- Record `DOCS_DELTA.md` (no maintained-doc changes from review) and `STATUS` DONE regardless of
  the verdict.
