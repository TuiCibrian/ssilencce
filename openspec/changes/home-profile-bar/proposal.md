# Home floating header centring and profile floating header

## Why

- The Home overflow (three-dots) icon is not optically centred in its floating Aurora circle:
  AppCompat's overflow button carries asymmetric 6/10 dp start/end padding, while the other
  circle actions are icon-only and centred.
- The profile screen still exposes its edit entry as a separate floating pencil circle below
  the toolbar. It does not match the Home floating header and leaves the profile without a
  persistent back/edit/overflow header row.

## What Changes

- Zero the inherited padding of the Aurora app-bar action views before they are sized as
  56 dp floating circles, so every icon (including the overflow three dots) is centred in
  both the plain and floating states.
- Add a Compose `ProfileFloatingHeader` built from the same 56 dp glass circles as the Home
  header (AuroraDesign.floatingCircleSize, glass fill, hairline border, 2 dp elevation,
  8 dp gap, 16 dp horizontal insets): Back at the start; Edit and overflow at the end.
- The overflow keeps the current menu (Share profile card / Customize profile).
- Remove the old floating pencil; Edit still opens the existing edit sheet and Back
  navigates up. The non-Aurora profile keeps its standard app bar and gains the Edit action
  there instead of the floating pencil.
- No preference keys, Room schema changes, new strings or background work.
