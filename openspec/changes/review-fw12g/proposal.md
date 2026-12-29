# review-fw12g — focused review of both fw12g briefs

## Why

Both fw12g features (`np-video-lyrics-v2-fw12g` and `np-video-pause-fw12g`) and their docs-sync
are integrated and the full 5-task gate passed; one short read-only review covers all 11 brief
items plus the director findings against baseline `ab16fd18f45edf59a41540e533239d744a5de175`.

## What Changes

- Review-only: no source, resource, build or maintained-doc edits, no builds, no device use,
  no internal agents.
- Verified touch routing, auto-hide holds, gaps/intro/song-change/translation states,
  placement/landscape/legacy, TalkBack, Back handling, observers/lifecycle, recomposition,
  unchanged no-video/In-cover behavior, and the shadow/header fixes from the archived
  screenshots and source.
- Findings recorded in `REVIEW.md` (`HIGH_COUNT: 4`, `VERDICT: FAIL`), evidence checks in
  `QA_REPORT.md`, no maintained-doc delta in `DOCS_DELTA.md`.
