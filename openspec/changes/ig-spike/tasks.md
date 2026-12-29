# Tasks: Instagram Stories cover share (debug spike)

- [x] Add `github.FACEBOOK_APP_ID` / `playstore.FACEBOOK_APP_ID` to `public.properties`.
- [x] Expose `BuildConfig.FACEBOOK_APP_ID` in every flavor (empty on fdroid).
- [x] Add `<queries>` for `com.instagram.android` + `com.instagram.share.ADD_TO_STORY`.
- [x] Add FileProvider cache path for the rendered Story image.
- [x] `InstagramStoryShare`: availability check, cover load, palette, 1080x1920 render,
  cache JPEG, content URI + read grant, Story intent extras, debug-only resolve log.
- [x] Classic Now Playing overflow item, hidden when unavailable; failure toast.
- [x] Aurora Compose overflow item, hidden when unavailable.
- [x] English strings next to the existing share strings.
- [x] Compile gate green.
- [x] Focused diff self-review; DOCS_DELTA written.
