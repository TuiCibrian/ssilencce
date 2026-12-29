# Docs delta — player-repeat-width

## docs/FEATURES.md

Add this bullet in section 1 (Playback & Audio), immediately after the
**Repeat/shuffle icon family (R2 rounded)** bullet:

- **Responsive player action row** — The Now Playing action row fits the available width in
  every player style (Aurora and the seven legacy styles, portrait and landscape). The Aurora
  row lays favorite, details, add to playlist, overflow, the repeat pair (Basic single button or
  Advanced song-end + queue-end) and Shuffle out as 48 dp actions that share the width; when a
  narrow panel cannot hold all seven, the left group and the repeat/shuffle group wrap onto a
  second line instead of clipping. Legacy transport rows make repeat, queue-end repeat,
  previous, next and shuffle 48 dp touch targets in a spread chain around the fixed play
  button, so Shuffle stays reachable with the Advanced pair on a 360 dp wide screen.
  Expressive uses the button group's wrap mode as its narrow-panel fallback. Player icon
  buttons use 14 dp (standard) and 8 dp (Medium) padding so their 20/32 dp icons stay centred
  in the 48 dp touch target and are never clipped.

## docs/CODE_MAP.md

In the `ui/screen/player/aurora/AuroraPlayerScreen.kt` entry, replace this clause in
**Responsibilities**:

> a single static action row (favorite, details, add to playlist, overflow, repeat, shuffle);

with:

> a single width-aware `FlowRow` action row (favorite, details, add to playlist, overflow, the
> Basic repeat button or the Advanced song-end/queue-end pair, and shuffle) whose 48 dp actions
> share the width and wrap 4 + 3 when a narrow landscape column cannot hold seven in one line;

In the same entry's **Notes**, append:

> Peek and landscape content uses 8 dp side padding so seven 48 dp actions fit a 360 dp portrait
> screen; the legacy player rows use spread `ConstraintLayout` chains of 48 dp action buttons and
> the landscape side panels reserve enough width for six 48 dp actions.

Add this sentence to the `ui/screen/player/styles/expressivestyle/ExpressivePlayerFragment.kt`
entry (or its layout related-files note if that entry is layout-focused):

> The action group uses `overflowMode="wrap"` so surplus actions move to a second line instead of
> being clipped on narrow landscape panels.

## docs/MISSING_FEATURES.md

No change (this is a layout-fit fix, not a new feature).

## AGENTS.md

No change required; the condensed code map already describes the player action rows and their
repeat/shuffle actions.

## docs/agents/domain.md

No change (no new ADR).

## ADR

None. This is a layout/responsiveness correction with no architectural decision.

## Decisions

- The Aurora action row wraps the four secondary actions and the three repeat/shuffle actions
  onto two lines only when one line cannot hold seven 48 dp actions (narrow landscape column);
  360 dp portrait keeps one line after reducing content side padding from 14/16 dp to 8 dp.
- Legacy landscape side panels gain small cover margins (M3 8→12 dp, Gradient 0→16 dp,
  Expressive 0→16 dp with its 24 dp end margin removed) so six 48 dp actions fit at 640×360 dp
  landscape without reducing hit areas.
- Player icon buttons are 48 dp square touch targets (20 dp icon + 14 dp padding, 32 dp Medium
  icon + 8 dp padding, 64 dp Large icon + 4 dp padding); no action is hidden or moved to
  overflow.
