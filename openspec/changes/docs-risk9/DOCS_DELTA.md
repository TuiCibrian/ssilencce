# DOCS_DELTA — docs-risk9 (applied)

Status: applied; QA-planning only. This worker did **not** start an emulator/device, install an
APK or run any QA case. The compile-only gate was run once and passed.

## Why

Director/user **decision A (2026-12-04)** superseded the exhaustive 26-chunk plan. Chunk-01 is a
confirmed PASS, chunk-02 was allowed to finish, and the remaining emulator work was reduced to four
risk areas in five bounded fresh-session chunks. Old chunks 03-26 must not be run; visual work is
deferred to the Poco checklist.

## Files changed

- `openspec/changes/docs-sync9/QA_PLAN.md` — prepended the decision-A supersession note: chunk-01
  PASS and the in-flight chunk-02 retained; old chunks 03-26 cancelled; the new risk plan is
  authoritative; original chunk files stay as history.
- `openspec/changes/docs-sync9/RISK_QA_PLAN.md` — new authoritative plan: five risk chunks,
  mandatory silent `ssilencce-mcp`/launcher/mute rules, evidence roots `risk-01` … `risk-05`,
  stable finding IDs `R9-R<chunk>-<case>`, fixer → re-gate → failed-only retest, three-attempt
  stop rule, and "stop the AVD only after risk-05 passes".
- `openspec/changes/docs-sync9/risk-qa/chunk-01.md` — queues/playback (5 cases).
- `openspec/changes/docs-sync9/risk-qa/chunk-02.md` — named-queue backup/restore (3 cases).
- `openspec/changes/docs-sync9/risk-qa/chunk-03.md` — folder/library play-all (4 cases).
- `openspec/changes/docs-sync9/risk-qa/chunk-04.md` — lyrics A-B and translation (3 cases).
- `openspec/changes/docs-sync9/risk-qa/chunk-05.md` — search Back/IME (5 cases), including the
  final-only AVD stop.
- `openspec/changes/docs-sync9/USER_CHECKS_ON_POCO.md` — decision-A scope note, explicit
  "not checked / not promised" wording, export dimensions, and a general list-bottom/touch-target
  visual sanity item.
- `openspec/changes/docs-risk9/` — this record, proposal, tasks and STATUS.

## Decisions

- Exactly five risk assignments, 20 focused cases total (5/3/4/3/5); no broad UI sweep and no new
  emulator cases beyond decision A.
- Chunk-01 PASS and chunk-02's eventual result remain valid history. Neither `QA_STATE.md` nor any
  runtime evidence was rewritten. The coordinator's kit STATUS deferral is left as recorded.
- Old `qa/chunk-03.md` … `chunk-26.md` are not edited or renamed; they are history, not assignments.
- All visual items named in decision A are moved to `USER_CHECKS_ON_POCO.md`; that checklist is not
  behavioral evidence and does not claim every screen was exercised.
- Deterministic lyrics mismatch probing is allowed only under `risk-04` runtime evidence; no app
  source, Gradle test source set or test configuration is added.
- The AVD is stopped only after the final risk chunk passes; a final-chunk failure leaves it for
  the failed-only retest.

## Preserved / not changed

- App source, resources, version classes, tests, README, metadata, configs, maintained docs, ADRs
  and git history are untouched.
- `runtime/verify/results/run9/QA_STATE.md` and the existing chunk-01/02 evidence are untouched.
- No emulator, device, APK install or screenshot was produced by this worker.

## Verification

- `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL` in 19s, exit 0
  (`:app:compileGithubDebugKotlin`, compile only; log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\docs-risk9.log`).
- Focused self-review against the working tree: only the QA planning docs above and the new
  `openspec/changes/docs-risk9/` record are new/modified; the seeded integrated changes are
  inherited and were not edited.
- `risk-qa/` contains exactly five files; each chunk is self-contained, repeats the silent
  AVD/launcher/mute/evidence/finding rules and has at most five focused cases.
