# ADR-045: Ordered Playback State and Session Consent

## Status

Accepted. Amends ADR-012, ADR-041 and ADR-042. Partially superseded by ADR-047 only for the
Settings-restore SharedPreferences cache/write-back contract; all ordered-state, session-consent
and same-UID command decisions below remain in force. Amended by ADR-088 (run 12 fw12e): the
debounce timer is gone (saves coalesce per main-loop turn), the writer commits playback
preferences in the same serial order and awaits completion for explicit queue commands, and
restore prioritizes the active named-queue snapshot.

## Context

A queue edit can be followed immediately by pause or service destruction. A pending coalesced
save must not discard its playlist-save intent (run-12 fw12e removed the debounce timer; see
ADR-088), and independent final writes must not be overtaken by older writes. The exported media service also serves external controllers:
ordinary transport controls are public, but saved-queue switching and confirmation of an
in-app audio-focus prompt are not external contracts. A pending prompt must survive activity
recreation without granting stale consent.

## Decision

- Capture player values, media ids and the named-queue binding on Main. Keep playlist-save
  intent across the coalesced main-loop-turn save; pause immediately enqueues any pending
  playlist snapshot (ADR-088).
- Send immutable snapshots through one application-owned `PlaybackStateWriter` channel.
  Normal saves, outgoing named-queue saves, playback-preferences commits and the final service
  snapshot share this order (ADR-088).
  Use the existing transactional named/global replacement DAO methods. Resume-only saves
  update only resume metadata. No database write or blocking wait runs on Main.
- Before releasing the player, `PersistentStorage.finish()` enqueues a final full snapshot
  and ignores subsequent release callbacks. Restoration awaits a channel barrier before
  reading the saved queue, including after a fast service recreation in the same process.
- Advertise and dispatch restore, named-queue switch and audio-focus state/consent commands
  only for controllers with the app's UID. Keep standard media, Auto and Bluetooth controls
  and the existing public repeat/shuffle/favorite commands available externally.
- Intercept explicit play, pause and `setPlayWhenReady` intent in `AdvancedForwardingPlayer`.
  Repeated play preserves a pending Ask without rearming it; even a no-op explicit pause
  clears consent. Focus-driven internal pauses use the wrapped ExoPlayer directly.
- Give each Ask a unique request id. Confirm/cancel commands must match that live id.
  A no-argument Compose `DialogFragment` retains its request through recreation, and the
  activity reconciles it with authoritative session state on connection/resume. Lifecycle
  teardown does not count as cancellation. Focus-state events target same-UID controllers.

## Consequences

- Queue edits survive service teardown and the coalesced save's next-turn commit; older
  in-flight writes cannot replace a newer final snapshot. This is service-lifecycle safety,
  not synchronous process-kill durability: Android can still kill the whole process before
  queued IO drains, and the tiny in-flight write itself remains unguaranteed (ADR-088).
- Room and SharedPreferences remain separate stores; a queue snapshot writes its Room
  transaction first and then commits the playback preferences on the same IO writer, so the
  two commits are ordered but not one atomic transaction (ADR-088).
- A stale/restored prompt cannot confirm another request, and a disconnected UI never implies
  consent. Public media transport remains usable without access to app-private commands.
