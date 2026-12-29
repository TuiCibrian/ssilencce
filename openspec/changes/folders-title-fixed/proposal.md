# folders-title-fixed

## Why

In Folders the level name still moves with the list. The hierarchical tab already puts the
current folder name in the toolbar, but the app bar is only implicitly pinned by the Aurora
style pass; the flat-mode folder detail replays the folder name as a large collapsing title
inside the scrolling header, so it visibly scrolls away. The user decision is that the folder
name/breadcrumb is shown once, fixed at the top, with the list scrolling beneath it.

## What Changes

- Folders (hierarchical, Aurora): pin every app bar child and collapse any residual app-bar
  offset when the screen is created, so the current folder title and the ancestor breadcrumb
  never move. Aurora continues to name the level in the toolbar and show only ancestors in the
  breadcrumb; the play-all row keeps no duplicate source name. The keep-title tag is re-read on
  every scroll pass so a late tag set cannot leave the title fading/translating.
- Folder detail (flat mode, Aurora): stop drawing the large collapsing folder title; the folder
  name lives once in the pinned toolbar. The play-all row and the list still scroll/collapse
  below that fixed title.
- Legacy appearance keeps its existing collapsing detail header and its "Folders" toolbar title
  plus full-path breadcrumb.
