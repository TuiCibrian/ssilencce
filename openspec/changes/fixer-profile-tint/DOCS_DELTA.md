# fixer-profile-tint — docs delta

## Change

- `app/src/main/res/layout/item_toolbar_profile_avatar.xml`: replaced the placeholder
  `ImageView` attribute `android:tint` with `app:tint` (the layout already declares the
  `app` namespace). The `app:tint` form is the existing project pattern for image tinting
  (e.g. `item_list.xml`, `item_song_detailed.xml`, `glance_placeholder.xml`) and is what
  Lint's `UseAppTint` rule requires.

## Impact

- Mechanical lint fix only: same tint value (`?attr/colorOnPrimaryContainer`), same view,
  same behavior. No responsibilities change.

## Doc updates

- None. No entry is needed in `docs/CODE_MAP.md`, `docs/FEATURES.md`,
  `docs/MISSING_FEATURES.md`, `AGENTS.md`, `docs/agents/domain.md`, and no ADR is required.

## Decisions

- Kept the value unchanged and moved the line after the `android:` attributes to match the
  ordering used by other layouts in the project. No suppression was added.
