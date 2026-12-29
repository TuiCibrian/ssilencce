# Docs delta — home-profile-bar

No Room schema, preference keys, new strings or background work. The docs agent should apply the
following exact edits.

## docs/FEATURES.md

Replace in the **Profile hub** bullet:

Old: `On the profile screen a 56 dp glass pencil circle (`AuroraDesign.floatingCircleSize`) is the single edit entry, and the toolbar overflow opens **Customize profile**,`

New: `On the Aurora profile screen the header is a floating row of 56 dp glass circles (`AuroraDesign.floatingCircleSize`) aligned with the Home floating header: Back at the start, Edit and the overflow at the end; the overflow opens **Customize profile** and Share profile card, while the non-Aurora profile keeps its standard app bar with an Edit action,`

Replace in the **Aurora floating circles** bullet:

Old: `the floating header action pills, detail-header shuffle/search circles,`

New: `the floating header action pills (including the profile Back/Edit/More row and its centred overflow glyph), detail-header shuffle/search circles,`

## docs/CODE_MAP.md

Replace in the `ui/theme/AuroraHeaderScroll.kt` **Notes** paragraph:

Old: `Action views are sized from the token (`64 x 56 dp`), keep at least a 56 dp touch target and preserve target semantics.`

New: `Action views are sized from the token (`64 x 56 dp`), keep at least a 56 dp touch target and preserve target semantics. Before sizing, inherited action/menu padding is cleared so every icon-only action (including the AppCompat overflow button's asymmetric 6/10 dp padding) is centred in the painted circle in both the plain and floating header states.`

Replace in the `ui/screen/profile/ProfileScreen.kt` entry:

Old Responsibilities fragment: `Header avatar/username/bio with optional clamped header tint, 56 dp pencil as the only edit entry, toolbar overflow **Customize profile**,`

New Responsibilities fragment: `Header avatar/username/bio with optional clamped header tint, Aurora floating Back/Edit/overflow header row (`ProfileFloatingHeader`), standard app bar with Edit plus the same overflow when Aurora is off, overflow **Customize profile** and **Share profile card**,`

Old Dependencies: ``CollapsibleAppBarScaffold`, `ProfileAvatar`, `ProfileCommonUi`,`

New Dependencies: ``CollapsibleAppBarScaffold`, `ProfileFloatingHeader`, `ProfileAvatar`, `ProfileCommonUi`,`

Old Related files: `ProfileEditSheet.kt`, `ProfileModels.kt`, `ProfileCustomizeScreen.kt`, `ProfileInsightsSections.kt`, `ProfileRecapStory.kt`, `res/layout/item_toolbar_profile_avatar.xml`.`

New Related files: `ProfileFloatingHeader.kt`, `ProfileEditSheet.kt`, `ProfileModels.kt`, `ProfileCustomizeScreen.kt`, `ProfileInsightsSections.kt`, `ProfileRecapStory.kt`, `res/layout/item_toolbar_profile_avatar.xml`.`

Old Notes: `Legacy edit-hint/avatar-click duplicates are removed; the toolbar menu is the only Customize profile entry. Top-list rows are display-only in this version; no new queue/player actions.`

New Notes: `Legacy edit-hint/avatar-click duplicates are removed; the header Edit circle opens the existing sheet and the shared header overflow holds Customize profile / Share profile card. The Aurora header content reserves the 58 dp Home-style row plus an 8 dp gap. Top-list rows are display-only in this version; no new queue/player actions.`

Add a new file entry after the `ProfileScreen.kt` entry:

```markdown
- `ui/screen/profile/ProfileFloatingHeader.kt` — Aurora profile header circles and shared overflow menu.
  - **Purpose:** Match the Home floating header with 56 dp glass circles instead of the old floating pencil.
  - **Responsibilities:** Back at the start and Edit/More at the end (`AuroraDesign.floatingCircleSize`, glass fill, hairline border, 2 dp elevation, 8 dp gap, 4 dp side and 1 dp vertical insets inside the safe area), TalkBack labels, and the shared Share profile card / Customize profile dropdown used by the non-Aurora app bar.
  - **Inputs:** Back, edit, customize and share callbacks plus a modifier.
  - **Outputs:** Compose header row and overflow-menu callbacks.
  - **Dependencies:** Compose Foundation/Material 3, `AuroraDesign`, profile strings/icons.
  - **Consumed by:** `ProfileScreen`.
  - **Related files:** `ProfileScreen.kt`.
  - **Notes:** Always visible while the profile scrolls; the first content card starts below the header row.
```

Replace in the run-8 profile summary bullet near the end of `docs/CODE_MAP.md`:

Old: `56 dp pencil as only edit, Customize profile overflow,`

New: `floating Back/Edit/More glass header, Customize profile / Share profile card overflow,`

## AGENTS.md

Replace in the `ui/screen/` profile bullet:

Old: `profile/ (PF1 Compose local profile with the 56 dp pencil-only edit entry and Customize profile destination:`

New: `profile/ (PF1 Compose local profile with the floating Back/Edit/More glass header row (Home-style 56 dp circles) and Customize profile destination:`

## docs/MISSING_FEATURES.md

No change (no listed gap becomes implemented by this brief).

## docs/agents/domain.md and ADRs

No change and no new ADR: this is visual alignment of existing header actions and reuses the
existing profile edit/customize/share flows; it introduces no architectural decision.

## Decisions

- Aurora uses the custom floating circle header; non-Aurora keeps the standard `CollapsibleAppBarScaffold` app bar and receives an Edit icon action there instead of the removed floating pencil. This preserves the look users without Aurora enabled already have.
- The header row copies the Home action geometry exactly: 56 dp circles, 64 x 56 dp action slots (4 dp painted side inset), 8 dp between circles, 2 dp elevation, and a 58 dp bar under the safe-area inset.
- The overflow centring fix clears inherited padding for every Aurora action view and is reapplied whenever the toolbar rebuilds its actions, covering both the scrolled and unscrolled states.
- No new strings were needed: `back_action`, `profile_edit` and `action_more` already provide the TalkBack labels.
