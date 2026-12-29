# fixer-gate-semantics-fw2 — disable the queue row body while index actions are pending

## Why

The residual fix-wave 2 review passed with one concrete low accessibility/UX residual:
`QueueScreen`'s row-body `combinedClickable` (`role = Button`) stays enabled and announced while
`queueIndexActionsPending` intentionally makes its click callbacks no-ops (the committed-preview
acknowledgement window, normally short, up to the 2 s failed-move fallback). TalkBack could offer
an activation or long-click that does nothing. All functional review findings DR-1/DR-2/DR-3/PH-2
and QS-1..QS-4 are closed.

## What Changes

- `ui/screen/queue/QueueScreen.kt`: pass the existing `enabled = !queueIndexActionsPending` to the
  row body's `combinedClickable`. The callback guards, `role`, selection/long-click labels,
  drag/selection/order gating and IME behavior are unchanged.
- No other source, string, preference, schema, dependency, version, locale or test change.
