# randomize-icon — docs delta

## docs/FEATURES.md

- In the long repeat/shuffle paragraph (section "9. Shuffle & repeat modes"), replace
  "(randomize adds a filled R badge)" with
  "(randomize shows a rounded-square five-pip die)".
- Replace the bullet "**Repeat/shuffle icon family (R2 rounded)** — ... randomize (shuffle on
  plus a filled R badge). Widgets and notification providers reuse the shuffle glyphs, while
  their repeat artwork stays Media3/session-driven. ..." with:
  "**Repeat/shuffle icon family (R2 rounded)** — 24 dp vectors used by the player, queue header
  and lock-screen controls: repeat loop with a bold "1"/"Q", song and queue next arrows, song
  and queue stop glyphs, load-next-and-pause, shuffle off (two parallel arrows), shuffle on
  (crossed curves) and randomize (a rounded-square die with five pips). The System and Custom
  media notifications, Android Auto and the Glance widgets show the die while Randomize is the
  active shuffle state, and crossed arrows stay reserved for Shuffle off/on. Repeat artwork
  stays Media3/session-driven. The 12 combined two-axis drawables were removed."

## docs/CODE_MAP.md

- `core/appwidgets/WidgetExtension.kt` — in Responsibilities add
  "`PlaybackState.shuffleIconRes` (shuffle off / shuffle on / randomize die)"; in Outputs add
  "`shuffleIconRes`".
- `core/appwidgets/state/PlaybackState.kt` — in Responsibilities add
  "`isRandomizeMode` flag"; in Notes mention that the JSON default keeps existing widget state
  readable.
- `playback/library/AutoMediaButtons.kt` — in Responsibilities add "randomize custom die icon
  and title"; in Inputs add "randomize state"; in Notes add "`CommandButton.ICON_UNDEFINED`
  plus `setCustomIconResId(R.drawable.ic_randomize_24dp)` while Randomize is active."
- `playback/notification/SystemMediaButtons.kt` — in Responsibilities add "randomize die icon
  and title for the shuffle button"; in Inputs add "randomize state".
- `playback/notification/SsilencceMediaNotificationProvider.kt` — in Inputs add "current
  process shuffle state (Randomize)".
- `playback/notification/CustomLayoutMediaNotificationProvider.kt` — in Responsibilities add
  "randomize die icon/title for a configured shuffle button".
- In the "2026-11 run7 additions and integration updates" entry, replace the sentence
  "The 12 combined repeat drawables were deleted. Widgets and notification providers keep
  their Media3/session repeat artwork; they reuse the shuffle glyphs where configured." with:
  "`ic_randomize_24dp` is now the standalone R2 rounded-square die (16 × 16 rounded rect at
  4, 4, radius 4, 2.2 stroke, five pips); the crossed-arrow glyphs remain Shuffle off/on. The
  12 combined repeat drawables were deleted. Widgets (through the `isRandomizeMode` widget
  state), the System/Custom notification shuffle actions and Android Auto switch to the die
  while Randomize is active, and `PlaybackService` refreshes notification, media-button and
  widget icons when the shuffle mode swaps between Shuffle and Randomize (both keep
  `shuffleModeEnabled == true`). Repeat artwork stays Media3/session-driven."

## docs/MISSING_FEATURES.md

- No change. The shuffle/repeat gap section already says ssilencce matches the Musicolet
  on/off/randomize model and describes the floating modal; the icon glyph is not a listed gap.

## AGENTS.md / docs/agents/domain.md / ADRs

- No change: no new architectural decision, dependency, layer, persistence format or Room
  schema change.

## Decisions

- The Classic notification provider has fixed previous/play/next/favorite/close actions and no
  shuffle action, so there is no Randomize state to draw there. `PlaybackTileService` has no
  shuffle control either. No new buttons were added to those surfaces.
- Randomize keeps a single drawable: its pips are filled white inside the 2.2 R2 stroke
  rounded square, and the host tint colors them like the rest of the glyph. No
  `ic_randomize_on_24dp` variant was added because Randomize has one visual state.
- The widget PlaybackState JSON gains `isRandomizeMode` with a `false` default so old DataStore
  snapshots decode unchanged; no Room schema change is involved.
