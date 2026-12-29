# Proposal: Instagram Stories cover share (debug spike)

## Why

Roadmap "Instagram Stories" (run 8) needs a small end-to-end spike to prove the direct
`com.instagram.share.ADD_TO_STORY` handover on the user's POCO C75 before the full share flow
ships in run 10. The emulator has no Instagram, so this build must prove availability gating,
flavor packaging and intent construction, and let the user read the resolution result from
logcat on the real phone.

## What Changes

- Add the public Facebook App ID `1916927689719286` to `public.properties` for `github` and
  `playstore` only, exposed as `BuildConfig.FACEBOOK_APP_ID` in every flavor (empty on `fdroid`).
- Add the Android 11+ `<queries>` entries for `com.instagram.android` and the Stories action.
- New `InstagramStoryShare`: resolves `com.instagram.share.ADD_TO_STORY`, loads the current
  cover, extracts the cover palette, renders a 1080x1920 JPEG (cover centered on a vertical
  palette gradient) in the cache, exposes it through the existing FileProvider, grants the URI
  to Instagram, passes `source_application` and top/bottom palette colors, and logs the
  resolution result in debug builds only.
- Now Playing overflow (classic toolbar and Aurora Compose chrome): "Share cover to Instagram
  Stories (beta)" appears only when the App ID exists and Instagram resolves the action.
  Failures show a toast and never crash.
- `fdroid` has no App ID and therefore no entry.

## Impact

- Modified: `public.properties`, `app/build.gradle.kts`, `AndroidManifest.xml`,
  `res/xml/provider_paths.xml`, `res/menu/menu_now_playing.xml`, `values/strings.xml`,
  `AbsPlayerFragment`, `AuroraPlayerFragment`, `AuroraPlayerScreen`.
- New: `ui/screen/player/share/InstagramStoryShare.kt`.
- No Room, preference, version or test changes.
