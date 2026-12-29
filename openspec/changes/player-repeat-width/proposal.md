# Player action row fits every width

## Why

With the Advanced repeat tab selected, Now Playing shows two repeat actions (song end +
queue end). On a 360 dp wide device the extra action overflows the action row, so the
Shuffle mode action is pushed off screen and becomes unreachable in Aurora and in some
legacy player styles (notably the side-panel layouts in landscape).

## What Changes

- Aurora Now Playing (all seven cover styles, portrait and landscape): the action row is a
  single `FlowRow` of 48 dp actions that distributes the available width; when seven actions
  cannot fit (narrow landscape column) the favorite/info/playlist/more group and the
  repeat/shuffle group wrap onto a second line instead of clipping. Horizontal content
  padding is reduced slightly so seven 48 dp actions fit a 360 dp portrait screen.
- Legacy player control layouts (Default, Plain, M3, Gradient, Full cover, Peek, Expressive):
  the existing spread chain keeps the repeat, queue-repeat, previous, next and shuffle buttons
  at 48 dp touch targets that share the available panel width through their gaps, while the
  transport play button keeps its size. Landscape side panels are widened a few dp (cover
  margins) so six 48 dp actions fit on a 360 dp device in landscape.
- Expressive action group uses the MaterialButtonGroup wrap mode as a fallback so extra
  actions move to a second line instead of being clipped on very narrow panels.
- Player icon buttons become 48 dp square touch targets (20 dp icon + 14 dp padding; 32 dp
  Medium icons + 8 dp padding) so icons stay centred and unclipped.
