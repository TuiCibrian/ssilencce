# ime-chrome

## Why

The run-9 quick-search fix did not reach the keyboard: the pinned bottom search pill and the mini
player are later children of the shell, so the app bar's `fitsSystemWindows` consumption strips the
IME inset before it reaches them. The activity therefore reported `imeBottomInset == 0`, the field
stayed behind the keyboard (QA finding R9-R5-1), the mini player stayed behind it, and clearing the
query through Back did not return the list to its pre-search scroll position.

## What Changes

- Read the software keyboard from the window's root insets (`ImeInsets.bottom`) instead of the
  consumed per-child dispatch copy, with a visible-display-frame fallback.
- Register the shell insets listener on the shell root and publish the real IME height, so every
  pinned search host (library lists, detail lists, queue screen) gets the same value.
- Raise the Aurora mini-player peek together with the pinned search pill while the IME is visible
  (`IME + mini player + search accessory`), restoring the normal navigation-row stack when the
  keyboard closes.
- Remember the list scroll origin when a quick search starts and restore it when Back/the clear
  action empties the query, for both top-level lists and detail lists; apply the same contract to
  the queue search list.
