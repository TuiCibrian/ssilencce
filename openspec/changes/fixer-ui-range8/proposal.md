# Proposal: Fix customizer circle cover shape range error

## Why

Checkpoint 4 lint fails with a single `Range` error in `ui/theme/CoverShapeStyling.kt`: `RelativeCornerSize` takes a fraction of the smaller dimension in `0.0..1.0`, but the circle branch passed `50f`. The value is invalid, so the circle cover shape would also not render as intended.

## What Changes

- Pass the valid `0.5f` fraction (50% of the smaller side) to `RelativeCornerSize` for `CoverShape.Circle`, producing a true circle/ellipse.
- Keep `Square` and `Rounded` behavior, call sites and preferences unchanged.
- No suppression, lint baseline, or schema/version changes.
