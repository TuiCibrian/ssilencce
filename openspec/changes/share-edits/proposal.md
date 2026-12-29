# Proposal: Edit sharing sheet and direct Instagram Stories

## Why

The image/video editor can save and share an edit, but the flow is a panel with two buttons and
there is no Instagram Stories hand-over. Run 10's F10 share feature needs one sheet with the three
destinations (direct Stories, gallery, other apps), an Instagram-native preset and a truthful
caveat about copyrighted music. The run-8 ig-spike proved availability checks and the
`ADD_TO_STORY` intent with a cover-only beta entry; the final implementation must reuse that code
for the whole rendered edit.

## What Changes

- The editor's top-bar **Export** action opens a Compose bottom sheet that keeps the Image, Video
  and GIF format choices (and the video audio/source options) and lists **Instagram Stories**,
  **Save to gallery** and **Other apps**. Instagram is only listed when the build has the public
  App ID and Instagram resolves `com.instagram.share.ADD_TO_STORY`.
- Instagram sharing renders the whole edit: a 1080x1920 JPEG for images, or a 1080x1920 H.264
  30 fps / AAC 48 kHz MP4 for videos and GIF/animated exports. The intent carries
  `source_application`, the content URI with read grants and the top/bottom palette colors.
- The Instagram preset picks the best 20 s: a repeated-lyric chorus window from synced lyric
  timings, the user's audio range when it is 20 s or shorter, or a 30% fallback. A user range
  longer than 20 s is exported in full at the same 1080x1920 preset, saved to `Movies/ssilencce`
  and the editor offers to open Instagram for a manual upload.
- The first Instagram share shows a one-time dialog explaining that Instagram may mute or block
  copyrighted music and that its music sticker cannot be added from another app.
- The ig-spike "Share cover to Instagram Stories (beta)" Now Playing entry becomes **Create cover
  edit**: it opens the same editor prefilled with the Cover loop template, Story format and no
  lyrics, and the beta label disappears.
- No Room schema change, no new dependency, no version change and no test changes.

## Impact

- Modified: `ui/screen/player/share/InstagramStoryShare.kt`, `ui/screen/edits/ImageEditorScreen.kt`,
  `ui/screen/edits/ImageEditorViewModel.kt`, `ui/screen/edits/ImageEditorDialogFragment.kt`,
  `ui/screen/lyrics/LyricsUiState.kt`, `ui/screen/lyrics/InlineLyrics.kt`,
  `ui/component/base/AbsPlayerFragment.kt`, `ui/screen/player/aurora/AuroraPlayerScreen.kt`,
  `ui/screen/player/aurora/AuroraPlayerFragment.kt`, `MainModule.kt`, `util/Preferences.kt`,
  `res/menu/menu_now_playing.xml`, `res/values/strings.xml`, `AndroidManifest.xml`.
- New: `core/model/edits/InstagramStoryPreset.kt`,
  `ui/screen/edits/ImageEditorExportSheet.kt`, `ui/screen/edits/ImageEditPrefills.kt`.
