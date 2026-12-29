# Proposal - merger-settings9 (run 9)

## Why

Integrate the `ui-dialogs-settings` patch into the run-9 merger seed (seven wave-1 briefs,
icon-semantics, the reconciled ux-ime-nav A+B work and ui-kit) without regressing the shared
floating-chrome padding, IME handling, search Back/origin behaviour, semantic icons or the
AuroraModal/AuroraSheet/legacy-bridge container standard.

## What Changes

- Apply `patches/ui-dialogs-settings.patch` with a 3-way merge: every settings-owned dialog and
  sheet moves to the shared Aurora modal/sheet containers and their View bridges.
- Resolve the eight conflicts in favour of the shared containers while keeping the inherited
  padding/IME helpers:
  - clear-queue/song-click choice modals, ignore-keywords sheet, tag-separator modal;
  - scrobbling login sheet (retains inherited `imePadding`);
  - ghost settings (retains `floatingChromeBottomPadding` for the full-screen list);
  - setup folder picker (retains the inherited list bottom padding);
  - sound sheet (retains `imePadding` + `modalBottomPadding`).
- Keep every original preference key, default, validation, immediate-persist or Done-persist
  behaviour and FragmentResult contract.
- Preserve the update dialog's previous "dismiss without download marks the release ignored"
  behaviour under the new custom modal.
- Keep the imported `ui-dialogs-settings` brief records unchanged. Room stays v11; no new
  preference key, schema, version, test, README or metadata change.
