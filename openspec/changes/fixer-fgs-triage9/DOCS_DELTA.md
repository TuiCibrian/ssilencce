# DOCS_DELTA - fixer-fgs-triage9

## docs/CODE_MAP.md

Update `playback/PlaybackService.kt` -> **Notes** by appending:

> Cold media-button starts that arrive while the app content is visible satisfy the platform
> foreground-start requirement with a deferred secret placeholder (`startForeground` immediately
> followed by `stopForeground(REMOVE)`) before the visible-UI gate withholds the real media
> notification; the normal activity-stop path still posts and promotes the real notification.

## AGENTS.md

In the `playback/PlaybackService.kt` bullet, after `the app-visible notification gate and recents lifecycle,`
insert:

> including the media-button foreground-start handshake that keeps a visible-UI start from
> violating the platform `startForegroundService` contract,

## docs/FEATURES.md

No user-facing feature change. This is a stability/lifecycle fix; notification visibility and
close/stop behavior are unchanged.

## docs/MISSING_FEATURES.md

No change.

## ADR

No new ADR: this is a localized foreground-service lifecycle correction, not an architectural
decision. It follows the existing `AppVisibility` notification policy.

## Decisions

- Trigger only for `Intent.ACTION_MEDIA_BUTTON` while `AppVisibility.isAppContentVisible`; this is
  the path `androidx.media3.session.MediaButtonReceiver` uses with `startForegroundService()`.
- Keep the real notification hidden while the UI is visible. The placeholder uses the existing
  media notification channel and ID, is deferred/secret where supported, and is removed in the
  same main-thread turn.
- No changes to close-from-notification, paused-suppression, task removal, queue binding or the
  active-named invariant.

## Pending runtime verification

Exact QA-only reproduction/check is in `TRIAGE.md`; no runtime PASS is claimed by this change.
