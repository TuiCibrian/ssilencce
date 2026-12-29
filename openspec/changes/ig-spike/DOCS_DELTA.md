# Docs delta — ig-spike

Worker `ig-spike`. No docs file was edited in this worktree; apply the following with the docs-sync
agent.

## docs/FEATURES.md

Add a bullet in section **7. Now Playing Screen**, directly after the existing
"**Share Now Playing**" bullet:

- **Instagram Stories cover share (beta)** - `github` and `playstore` debug builds can hand the
  current cover to the Instagram Stories editor through the direct
  `com.instagram.share.ADD_TO_STORY` intent (no share sheet). The Now Playing overflow (classic
  toolbar and Aurora Compose chrome) shows **Share cover to Instagram Stories (beta)** only when
  `BuildConfig.FACEBOOK_APP_ID` is non-empty and `com.instagram.android` resolves the action
  (Android 11+ `<queries>` included); it is hidden otherwise. The app renders a 1080x1920 JPEG with
  a center-cropped square cover on a vertical gradient built from the cover palette, writes it to a
  FileProvider-backed `instagram_story/` cache folder, grants the URI to Instagram and passes
  `source_application`, `top_background_color` and `bottom_background_color`. `fdroid` ships an
  empty App ID and therefore never shows the entry. Failure shows a toast; the resolution result is
  logged in debug builds only (`InstagramStoryShare` tag). This is the run-8 spike; the full
  Story/edit share flow remains roadmap run 10.

## docs/MISSING_FEATURES.md

No change. There is no "Instagram Stories" missing-feature bullet in the current file (the
Instagram mention under excluded store-identity links is unrelated). Directive again when the full
share flow ships in run 10: Instagram Stories is no longer missing, only the edit/recap share cards
remain.

## docs/CODE_MAP.md

Add this per-file entry in the `ui/screen/player/` group (next to the screencast/share entries):

- `ui/screen/player/share/InstagramStoryShare.kt` - direct Instagram Stories cover share (debug
  spike).
  - **Purpose:** Hand the current cover to the Instagram Stories editor through
    `com.instagram.share.ADD_TO_STORY` on builds that carry a Facebook App ID.
  - **Responsibilities:** App-ID + `resolveActivity` gating (`MATCH_DEFAULT_ONLY`, Android 11+
    `<queries>`), cover load through `ArtworkStore`, palette extraction, 1080x1920 JPEG render
    (center-cropped cover on a vertical palette gradient), FileProvider cache write, explicit read
    grant to `com.instagram.android`, intent extras (`source_application`,
    `top_background_color`, `bottom_background_color`), and debug-only resolution logging.
  - **Inputs:** Context, current `Song`.
  - **Outputs:** Launched Instagram intent or `false` on failure; `isAvailable(context)` for menu
    visibility.
  - **Dependencies:** `ArtworkStore`, `PaletteProcessor`, `FileProvider`, `BuildConfig.FACEBOOK_APP_ID`.
  - **Consumed by:** `AbsPlayerFragment` (classic overflow), `AuroraPlayerFragment` /
    `AuroraPlayerScreen` (Aurora overflow).
  - **Related files:** `public.properties`, `app/build.gradle.kts`, `AndroidManifest.xml`,
    `res/xml/provider_paths.xml`, `res/menu/menu_now_playing.xml`.
  - **Notes:** No Room, preference or backup change. `fdroid` has an empty App ID and no entry.

Update these condensed entries:

- `ui/component/base/AbsPlayerFragment.kt` - append "Instagram Stories cover share entry, hidden
  unless the build has an App ID and Instagram resolves `com.instagram.share.ADD_TO_STORY`".
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` - append "availability-gated Instagram Stories
  cover entry in the overflow".
- `res/menu/menu_now_playing.xml` - append "`action_share_instagram_story` (Instagram Stories beta
  entry, runtime-hidden when unavailable)".
- `res/xml/provider_paths.xml` - append "`instagram_story/` cache path for the rendered Story
  image".
- `app/src/main/AndroidManifest.xml` - append "queries for `com.instagram.android` and
  `com.instagram.share.ADD_TO_STORY`".
- `app/build.gradle.kts` - append "`FACEBOOK_APP_ID` BuildConfig field for every flavor (empty on
  fdroid)".
- `public.properties` - `github.FACEBOOK_APP_ID` / `playstore.FACEBOOK_APP_ID` = public Facebook
  App ID `1916927689719286`.

Add a run-8 section note (same run-8 bullet style used by docs-sync):

- `ui/screen/player/share/InstagramStoryShare.kt`, `ui/component/base/AbsPlayerFragment.kt`,
  `ui/screen/player/aurora/AuroraPlayerFragment.kt`, `AuroraPlayerScreen.kt`,
  `res/menu/menu_now_playing.xml`, `res/xml/provider_paths.xml`, `AndroidManifest.xml`,
  `public.properties`, `app/build.gradle.kts`, `res/values/strings.xml` - Instagram Stories debug
  spike: public App ID for github/playstore only (empty fdroid field, no entry), Android 11+
  visibility queries, 1080x1920 cover-on-palette JPEG through FileProvider, explicit URI grant,
  `source_application` + top/bottom palette colors, resolution result logged in debug builds only.
  No Room schema change, no preference, no version change.

## ADR contribution (docs-sync owns ADR-079)

Suggested additional section in `docs/architecture/ADR-079-share-cards-and-instagram-app-id.md`:

### Instagram Stories App ID packaging (run-8 spike)

- **Context:** Direct Stories sharing requires a public Facebook App ID and the
  `com.instagram.share.ADD_TO_STORY` intent; the emulator cannot hold Instagram, and the F-Droid
  build must stay free of the Meta App ID.
- **Decision:** Store the public App ID as `github.FACEBOOK_APP_ID` and
  `playstore.FACEBOOK_APP_ID` in `public.properties`, expose `BuildConfig.FACEBOOK_APP_ID` in
  every variant (empty default), and gate the UI on both a non-empty ID and
  `PackageManager.resolveActivity` after declaring the Instagram package/action in `<queries>`.
  The rendered 1080x1920 JPEG lives in `cache/instagram_story/`, exposed through the existing
  FileProvider, and the URI is granted explicitly to `com.instagram.android`.
- **Consequences:** `fdroid` compiles the same source with an empty ID and shows no entry; the
  App ID is public, not a secret; the spike can be diagnosed on a real device through debug-only
  `InstagramStoryShare` log lines. Direct intent extras are `source_application`,
  `top_background_color` and `bottom_background_color` (roadmap naming), not a generic share
  sheet. Full edit/recap sharing in run 10 reuses this packaging decision.

## Decisions

- `public.properties` uses flavor-prefixed keys plus an empty BuildConfig default so shared
  main-source code compiles for `fdroid` while only `github`/`playstore` receive the App ID.
- The Story image uses the existing `ArtworkStore` loader (MediaStore/folder/embedded art and the
  disable-album-art policy keep working) instead of adding a second cover pipeline.
- Menu visibility is decided at runtime: the XML item is always declared and hidden with
  `isVisible = false`; the Aurora Compose list only emits the row when available.
- No success toast is shown (Instagram opening is the feedback); only failures toast, and no
  crash path is left.
