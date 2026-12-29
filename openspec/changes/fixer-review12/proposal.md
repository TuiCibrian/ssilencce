# fixer-review12 — run-12 codecheck fixes

Why: `/codecheck` review of run-12 downloads returned FAIL with SEC-1
(unbounded/unverified audio download), SPEC-1 (cancel/skip race resurrects
jobs), PERF-1 (presence recomputation storm) and A11Y-1/A11Y-2 (wrong form
labels) as must-fix. This change fixes those plus the small safe minors
(SPEC-3/4/5/6, PERF-6, SEC-3). GR-1 (R8/NewPipe keeps) is owned by
fixer-r8-12 and stays untouched.

What changes:
- Audio stream carries the extractor content length + duration; the
  pipeline enforces a duration/bitrate-derived byte cap, verifies byte
  completeness (extractor length and/or response header) and raw duration
  before encoding, and re-checks the staged MP3 duration at Verifying.
  Truncation/oversize is a retryable failure, never Done. Range resume
  unchanged.
- Cancel/skip persists the terminal stage under `claimMutex`; `processJob`
  re-reads and bails on terminal/non-claimable stages before each stage and
  before publish.
- Presence derives from one shared coarse flow in the manager (jobs +
  library-index version), debounced/distinct; per-meta flows are thin maps.
  ViewModel collects the shared map once instead of one flow per track.
- Per-track download button announces "Download <title>"; YouTube form
  fields get real `label`s.
- Zero-result search shows the existing empty state; shared links offered
  while already on Downloads are consumed in `onResume`; raw error codes
  map to localized strings; lyrics `Error` completes the song with Error
  status per guide §5; detail LazyColumn keys are unique per index;
  https→http redirect downgrades are refused for audio/cover fetches.
