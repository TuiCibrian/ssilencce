# DOCS_DELTA - share-edits (run 8 wave 5, F10 + Instagram Stories direct)

Apply after the `edits-image`, `edits-video`, `recap` and `ig-spike` deltas. This delta
**supersedes the ig-spike beta description**; do not leave both descriptions in the docs.

## docs/FEATURES.md - section 7 (Now Playing Screen)

1. Remove the ig-spike bullet **Instagram Stories cover share (beta)** (the bullet that ends
   "This is the run-8 spike; the full Story/edit share flow remains roadmap run 10.").
2. Insert this bullet immediately after the **Video and GIF edit exports** bullet from the
   `edits-video` delta:

- **Share edits (export sheet)** - The editor's top-bar **Export** action opens one Compose bottom
  sheet with the Image / Video / GIF format chips, the video **No audio** switch and the
  Template/Song video background chips, plus three destinations: **Instagram Stories**, **Save to
  gallery** and **Other apps**. Save to gallery keeps the existing MediaStore output (`Pictures/ssilencce`
  for PNG/GIF, `Movies/ssilencce` for MP4, API 29+); Other apps opens the Android share sheet with the
  selected format's MIME. **Instagram Stories** is only listed when `BuildConfig.FACEBOOK_APP_ID` is
  non-empty and `com.instagram.android` resolves `com.instagram.share.ADD_TO_STORY` for image or
  video (Android 11+ `<queries>` includes both MIME types); `fdroid` ships an empty App ID and never
  shows it. A direct Story hands over the whole edit (1080x1920 JPEG for images, 1080x1920 H.264
  30 fps / AAC 48 kHz MP4 for videos) through `cache/instagram_story/` and the existing FileProvider,
  with an explicit read grant, `source_application`, `top_background_color` and
  `bottom_background_color` from the edit palette. The Instagram preset picks the best 20 s: the
  user's audio range when it is 20 s or shorter, otherwise the most repeated synced lyric line after
  the intro (3 s lead-in) or the 30% fallback; the preset never changes the saved draft. An explicit
  user range longer than 20 s is exported at the same 1080x1920 preset up to the existing 60 s video
  cap, saved to `Movies/ssilencce` and the editor offers to open Instagram for a manual upload with an
  explanation.
  GIF/animated edits are delivered to Stories as MP4. The first Instagram share shows a one-time
  notice that Instagram may mute or block stories that use copyrighted music and that its music
  sticker cannot be added from another app. The old beta cover-only overflow entry is now **Create
  cover edit**, a shortcut that opens the same editor prefilled with the Cover loop template, Story
  format, no title/artist/lines and the song's lyrics available in the Lines panel. Failures toast and
  never crash; no Room change and no new dependency.

## docs/MISSING_FEATURES.md

No change. Instagram Stories was not listed as a missing feature (the Instagram mention under
excluded store-identity links is unrelated). The ig-spike delta's note about "only the edit/recap
share cards remain" is now resolved by the bullet above.

## docs/CODE_MAP.md

Add these entries (paths relative to `app/src/main/java/com/ssilencce/`):

- `core/model/edits/InstagramStoryPreset.kt` - 20-second Stories preset.
  - **Purpose:** Resolves the direct-Instagram Story window from the user range or the synced
    lyrics.
  - **Responsibilities:** `TimedLine`, `Plan.Direct` / `Plan.ManualUpload`, 20 s duration, exact
    user ranges of 20 s or less, manual-upload decision for longer ranges, repeated-line chorus
    heuristic with a 15% intro skip / 3 s lead-in and a 30% fallback.
  - **Inputs:** Song duration, audio range, synced line texts and starts.
  - **Outputs:** Direct start/duration or ManualUpload.
  - **Dependencies:** `EditExportLimits`; Kotlin/Java regex only.
  - **Consumed by:** `ImageEditorViewModel`.
  - **Related files:** `ui/screen/edits/ImageEditorViewModel.kt`.
  - **Notes:** Pure function; no network or polling.

- `ui/screen/edits/ImageEditorExportSheet.kt` - Export destination sheet.
  - **Purpose:** One Compose bottom sheet for the editor's format, video options and the
    Instagram/gallery/share destinations.
  - **Responsibilities:** Format chips, No audio switch, video-source chips, determinate or
    indeterminate progress with cancel, availability-gated Instagram row, gallery row (API 29+)
    and Other apps row; Aurora glass styling.
  - **Inputs:** `ImageEditorUiState`, `instagramAvailable`, callbacks.
  - **Outputs:** Compose UI and destination callbacks.
  - **Dependencies:** `AuroraDesign`, `ShareCardStore.isGallerySaveSupported`, `EditExportFormat`,
    `EditVideoSource`.
  - **Consumed by:** `ImageEditorScreen`.
  - **Related files:** `ui/screen/edits/ImageEditorScreen.kt`.
  - **Notes:** Replaces the old in-panel save/share buttons; the default Image format is unchanged.

- `ui/screen/edits/ImageEditPrefills.kt` - Editor prefills.
  - **Purpose:** Non-recap editor starting drafts.
  - **Responsibilities:** `coverStory(song)`: Cover loop template, Story format, cover-blur
    background, no title/artist/lines, full audio range.
  - **Inputs:** `Song`.
  - **Outputs:** `ImageEdit`.
  - **Dependencies:** `core/model/edits`.
  - **Consumed by:** `AbsPlayerFragment` (`action_share_instagram_story`).
  - **Related files:** `ImageEditorDialogFragment`, `ImageEditorViewModel`.
  - **Notes:** The shortcut keeps all song lyrics available in the Lines panel without selecting
    any.

Replace the whole `ui/screen/player/share/InstagramStoryShare.kt` entry from the ig-spike delta
with:

- `ui/screen/player/share/InstagramStoryShare.kt` - whole-edit Instagram Stories hand-over.
  - **Purpose:** Hand a rendered edit image or MP4 to the Instagram Stories editor.
  - **Responsibilities:** App-ID + per-MIME `resolveActivity` gating (image and video `<queries>`),
    1080x1920 JPEG compression, MP4 copy into `cache/instagram_story/`, 24 h stale cleanup,
    FileProvider URIs with an explicit read grant, `source_application`, top/bottom palette colors,
    `ClipData` and `FLAG_ACTIVITY_NEW_TASK`, `openInstagram` launcher for manual uploads, debug-only
    resolution logging and failure returns.
  - **Inputs:** Context, rendered `Bitmap` or exported MP4 `File`, top/bottom colors.
  - **Outputs:** Launched Stories intent or `false`; `isAvailable(context)` for UI visibility.
  - **Dependencies:** `BuildConfig.FACEBOOK_APP_ID`, FileProvider (`getContentUri`), Android
    package manager.
  - **Consumed by:** `ImageEditorViewModel`, `AbsPlayerFragment`, `AuroraPlayerFragment`.
  - **Related files:** `res/xml/provider_paths.xml`, `AndroidManifest.xml`, `public.properties`.
  - **Notes:** No cover gradient render anymore; the editor's whole rendered card is the payload.

Update these existing entries:

- `ui/screen/edits/ImageEditorViewModel.kt` - adds `lineStartTimes` (synced lyric starts before
  duplicate removal), the Instagram export target, Story-format rendering override, 20 s chorus
  plan, whole-edit JPEG/MP4 Instagram delivery, palette top/bottom colors, full-range gallery export
  plus `InstagramManualUpload`, and the new `InstagramShared`/`InstagramManualUpload` events.
- `ui/screen/edits/ImageEditorScreen.kt` - top-bar Export opens `ImageEditorExportSheet`; one-time
  copyright/music-sticker `AlertDialog`; manual-upload `AlertDialog` with Open Instagram; the
  in-panel Export tool is removed.
- `ui/screen/edits/ImageEditorDialogFragment.kt` - adds the optional `lineStarts` argument and
  Koin parameter.
- `ui/screen/lyrics/LyricsUiState.kt` - `SelectableLyricLine.startMs` and the
  `lineStartsOrNull()` helper aligned with `selectableLines()`.
- `ui/component/base/AbsPlayerFragment.kt` - passes synced starts to the editor; the Instagram
  overflow item is now the cover-edit shortcut (hidden unless the App ID and Instagram resolve).
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` - the Instagram overflow row uses the
  cover-edit label and palette icon, still availability-gated.
- `res/menu/menu_now_playing.xml` - `action_share_instagram_story` is the cover-edit shortcut with
  the palette icon.
- `AndroidManifest.xml` - the Instagram `<queries>` now includes the video MIME type in addition to
  the image one.
- `util/Preferences.kt` - `instagramStoryInfoSeen` (default false) for the one-time notice.

## docs/agents/domain.md

No ADR count change (ADR-079 is already counted and owned by docs-sync).

## ADR-079 addendum (docs-sync owns the file)

Append this subsection to `docs/architecture/ADR-079-share-cards-and-instagram-app-id.md` and
replace the run-8 spike wording where it says the full share flow is pending:

### Direct edit sharing (run 10)

- **Context:** The editor now produces PNG, MP4 and GIF edits and needs one share surface with a
  direct Instagram Stories hand-over, a gallery save and the Android share sheet. Instagram accepts
  image backgrounds and videos up to 1080p/20 s; the F-Droid build must remain free of the Meta App
  ID.
- **Decision:** Keep the public App ID flavor packaging from the spike and add a single Compose
  export sheet. Images go to `ADD_TO_STORY` as 1080x1920 JPEGs; videos and GIF/animated edits go as
  1080x1920 H.264 30 fps / AAC 48 kHz MP4. The 20 s preset honors an explicit range of 20 s or
  less, otherwise uses a repeated-line chorus window from synced lyric timings (30% fallback) and
  never mutates the draft. A longer explicit range is exported in full (60 s cap), saved to
  `Movies/ssilencce` and the user is offered Instagram for a manual upload. Every payload is staged
  in `cache/instagram_story/` behind the existing FileProvider with an explicit read grant,
  `source_application` and palette top/bottom colors. A one-time preference-backed notice explains
  copyrighted-music muting and the unavailable music sticker.
- **Consequences:** `fdroid` still compiles the same source with no IG row. The direct path is
  user-initiated and bounded; failures toast. There is no Room schema, backup or new dependency
  change. The old beta cover share is replaced by the Cover loop editor shortcut.

## Decisions

- **Preset is destination-driven, not a visible editor chip.** Choosing Instagram in the export
  sheet applies the Story format, 20 s window and native video settings; the draft keeps the user's
  chosen format and audio range.
- **Explicit ranges win.** A user range of 20 s or less is shared exactly. A longer explicit range
  takes the gallery + manual-upload path rather than being silently shortened to the 20 s Stories
  limit (the existing 60 s video cap still applies). Only the default full-song range uses the
  chorus heuristic.
- **Chorus heuristic:** the most repeated normalized lyric line (at least two occurrences, at least
  three characters) whose occurrence starts after 15% of the song; the window starts 3 s before it.
  Without a repeated line, the first line near 30% is used; without timings, the 30% mark. Synced
  timings come from the launching lyrics state; no repository/network lookup runs in the editor.
- **GIF to Instagram becomes MP4.** The same video exporter is used at the Story size; the audio
  follows the video `No audio` state (default on), because the GIF tab has no separate audio switch.
- **Manual upload is explicit.** After saving a longer edit the editor shows a short explanation and
  an **Open Instagram** action instead of auto-launching over the dialog; the gallery file remains
  available when the user chooses Not now.
- **Cover shortcut template:** the only template named Cover is `EditTemplate.CoverLoop`; the
  shortcut uses it with Story format, no title/artist/lines, cover-blur background and the song's
  lyrics available for selection.
- **Gallery availability is unchanged:** the row stays hidden on API 26-28, matching the existing
  MediaStore save policy.

## Verification

- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1` -> BUILD
  SUCCESSFUL.
- No tests, no Room schema change, no new dependency, no version change.
