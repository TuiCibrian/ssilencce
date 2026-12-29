# DOCS_DELTA — fixer-high-fw12f

Container-only lint correction in `VideoOverlayLyrics.kt` (`BoxWithConstraints` -> `Box` in
`VideoNavigationLayout`). It restores the already-documented Now Playing lyrics/navigation
behavior (the existing geometry is unchanged) and introduces no new feature, API, preference,
string, schema or architectural decision.

## docs/CODE_MAP.md

No change needed. The `ui/screen/lyrics/` entry for `VideoOverlayLyrics.kt` already describes
the navigation layout/overlay; the widget container used inside `VideoNavigationLayout` is an
implementation detail not recorded per-composable.

## docs/FEATURES.md

No change. No user-facing behavior changes.

## docs/MISSING_FEATURES.md

No change.

## docs/agents/domain.md

No change (no new ADR).

## AGENTS.md

No change. The condensed Repository Code Map already covers `VideoOverlayLyrics` under
`ui/screen/lyrics/` without naming the internal container.

## docs/architecture/ADR-*.md

No new ADR. No architectural decision changed.

- Format/compile/assembly/lint receipts are in `QA_REPORT.md` and the git-excluded runtime
  logs under `runtime/verify/results/run12-fw12f/fixer-high-fw12f/`.

## Decisions

- Applied the review's documented minimum fix verbatim (line 876 `BoxWithConstraints(` ->
  `Box(`); kept the `BoxWithConstraints` import because `SyncedNavigationLyrics` (line 534)
  still uses its constraints.
- M1, M2, L1 and L2 from `review-fw12f/REVIEW.md` were deliberately not addressed (out of
  scope per brief); no restyle, refactor or new review.
- No device/emulator/ADB work; verification was off-device only (format, shared gate compiles
  for all three flavors, own `:app:assembleGithubDebug`, `:app:lintGithubDebug`).
