# Proposal — docs-risk9

## Why

Director/user decision A (2026-12-04) supersedes the exhaustive 26-chunk run-9 QA plan. The
10-minute smoke and the sample exhaustive chunk are enough to claim chunk-01 PASS; the remaining
work must be risk-based instead of a broad screen sweep. The in-flight `qa9-c02` is allowed to
finish, old chunks 03-26 are cancelled, and only four high-risk feature areas remain.

## What changes

- Prepend a supersession note to `openspec/changes/docs-sync9/QA_PLAN.md`: chunk-01 PASS and the
  in-flight chunk-02 are retained; old chunks 03-26 are not to be run; the new risk plan is
  authoritative. Original chunk files stay as history.
- Add `openspec/changes/docs-sync9/RISK_QA_PLAN.md` and exactly five fresh-session assignments:
  `risk-qa/chunk-01.md` … `chunk-05.md` (queues/playback, named-queue backup/restore,
  folder/library play-all, lyrics A-B/translation, search Back/IME; at most five cases each).
- Update `openspec/changes/docs-sync9/USER_CHECKS_ON_POCO.md` with the decision-A visual deferral
  and an explicit "not checked / not promised" scope.
- Record this planning change under `openspec/changes/docs-risk9/`.

No app/source, version, test, README, metadata, config, history, maintained-doc or ADR change.
No emulator/device/APK is used by this worker; runtime evidence and `QA_STATE.md` are untouched.

## Acceptance

- The five assignments are self-contained and repeat the silent `ssilencce-mcp` launcher, mute/0,
  evidence-root, finding-ID and failed-only-retest rules.
- Old chunks 03-26 are clearly cancelled without rewriting their files.
- The compile-only `.orchestra/build-gate.ps1` passes; the diff is limited to the QA planning docs
  and this record.
