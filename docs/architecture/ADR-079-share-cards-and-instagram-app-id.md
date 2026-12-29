# ADR-079: Share Cards and Instagram Stories App ID Packaging

## Status

Accepted (run 8, 2026-12). This ADR supersedes the earlier `ig-spike` beta description: direct
Instagram Stories support is availability-gated on release builds, not debug-only. Related
decisions: ADR-003 (flavors and source sets), ADR-031 (scoped storage/SAF), ADR-039 (explicit
release signing), ADR-053 (flavor-scoped Chromecast as the GMS/no-GMS precedent), ADR-078 (UI
customizer presets) and the existing FileProvider share paths.

## Context

Lyrics, the profile, recap pages and the edit editor all need to produce a polished image (and,
for edits, a short MP4) and send it to another app without duplicating layout or adding a
screenshot host. The edit editor additionally wants a direct Instagram Stories hand-over. Direct
Stories sharing requires the public Facebook App ID and the
`com.instagram.share.ADD_TO_STORY` intent; the F-Droid build must remain free of the Meta App ID.
The app already exposes its own files through the existing FileProvider and writes gallery images
through MediaStore on API 29+, and it does not request legacy wide-storage permission.

The earlier `ig-spike` worker described a debug-only cover share. That description is obsolete:
DEBUG only controls diagnostic logging. Availability is App ID + intent resolution on every
build type, including release builds of `github`/`playstore`.

## Decision

- Render share cards with `ShareCardRenderer`: Compose `DrawScope` drawing at density 1 into an
  explicit pixel size, with a matching `TextMeasurer`. The same drawing functions produce the
  scaled on-screen preview and the full-resolution PNG; no `ComposeView`, WindowManager host or
  screenshot capture is involved, and rendering runs off the main thread.
- Use `ShareCardStore` for staging and delivery: write PNGs to `cache/share/`, expose them through
  the existing `${applicationId}.provider` FileProvider, add `FLAG_GRANT_READ_URI_PERMISSION` and
  clip data to `ACTION_SEND`, delete cards older than 24 hours on each write, and save to the
  gallery only on API 29+ via MediaStore `Pictures/ssilencce` with `IS_PENDING`. On API 26-28 the
  gallery action is hidden instead of requesting `WRITE_EXTERNAL_STORAGE`.
- Reuse the shared card model/store for the lyric card (4:5 and 9:16, cover-blur/palette/dark), the
  4:5 profile card, recap story pages and the image editor. The card limits and drawing code stay
  in `ui/component/compose/sharecard/` so the preview and export cannot drift.
- Package the public Facebook App ID as `github.FACEBOOK_APP_ID` and
  `playstore.FACEBOOK_APP_ID` in `public.properties`, expose it as `BuildConfig.FACEBOOK_APP_ID`
  for every variant with an empty default, and leave the `fdroid` value empty. The ID is public,
  not a secret.
- Gate the Instagram entry on a non-empty App ID plus `PackageManager.resolveActivity` for the
  action and the image or video MIME type. Declare the Instagram package and action (image and
  video) in Android 11+ `<queries>`. Availability is decided the same way on debug and release;
  `BuildConfig.DEBUG` only enables the `InstagramStoryShare` diagnostic log lines.
- Deliver images as 1080x1920 JPEGs and videos/GIF-animated edits as 1080x1920 H.264 30 fps /
  AAC 48 kHz MP4s. Stage payloads in `cache/instagram_story/` behind the FileProvider, grant the
  URI explicitly to `com.instagram.android`, and pass `source_application`,
  `top_background_color` and `bottom_background_color` from the edit palette.
- Use a 20-second Stories preset without mutating the draft: an explicit user range of 20 s or
  less is shared exactly; otherwise the most repeated synced lyric line after the intro (3 s
  lead-in) or the 30% fallback is used. A longer explicit range is exported in full (60 s cap),
  saved to `Movies/ssilencce`, and the editor offers a manual Instagram upload with an explanation
  rather than silently shortening it. The first Instagram share shows a one-time notice about
  copyrighted-music muting and the unavailable music sticker.
- Failures return false and show a toast; no crash path is left. The old beta cover-only entry is
  replaced by **Create cover edit**, which opens the same editor prefilled with the Cover loop
  template, Story format and no title/artist/lines.

## Consequences

- `fdroid` compiles the same source with no App ID and no Instagram row; it also has no Meta
  dependency. `github`/`playstore` expose the entry only when Instagram actually resolves it.
- The App ID being public is intentional; it is not treated as a credential. The direct path is
  user-initiated and bounded, and all payloads stay in the app cache/FileProvider or the gallery.
- Gallery save is unavailable on API 26-28 by design; sharing still works there.
- Share cards need no Room schema and no new preference except the one-time Instagram notice flag.
  Cache cleanup is opportunistic on the next write, so a cache can retain recent cards until then.
- The Instagram 20 s limit is enforced only for the direct hand-over; a longer explicit edit is a
  normal gallery export plus a manual upload, not a failed share.
- A missing/blocked Instagram package or a stale intent resolution simply hides the row or toasts;
  it never blocks the editor's PNG/MP4/GIF export.

## Related

- `openspec/changes/lyric-card/`, `openspec/changes/ig-spike/`,
  `openspec/changes/share-edits/`, `openspec/changes/profile-insights/`,
  `openspec/changes/recap/`.
- `docs/FEATURES.md` sections 3, 7 and 10, `docs/CODE_MAP.md` sharecard/player entries.
