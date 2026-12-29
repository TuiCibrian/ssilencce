# Docs delta

No documentation updates required: this is a narrow visual fix and no file
responsibilities change.

## Decisions

- The brief's premise assumes the integrated tree, where `fragment_mini_player.xml` already
  sizes the Aurora play/pause button with `@dimen/aurora_floating_circle_size` (56 dp). This
  worktree is based on BASE, so the fix is limited to deleting the runtime 48 dp override;
  the merged result inherits the 56 dp layout token on the integrated tree.
- No dimension resource was added or edited in this worktree to avoid duplicating or
  conflicting with the glass-circles integration.
