# Image edits (run 9 F9 / editor ED1)

## Why

Run 9 introduces shareable image edits built from the Now Playing screen and from selected
lyric lines. The lyric card already renders one fixed layout; users need templates, text
controls, backgrounds, formats, an audio range carried into the future video editor, and a
recent-edits list so a draft can be reopened exactly as it was.

## What Changes

- New full-screen Compose image editor with a 9:16 canvas preview, template carousel
  (Card, Karaoke, Cover loop, Minimal) and a bottom toolbar (Text, Lines, Background,
  Audio, Format) plus Export.
- Entry points: Now Playing overflow "Create edit" and the lyric selection bar
  "Create edit" (existing "Share as card", copy and share stay available in the same bar).
- Text controls: song title/artist visibility, caption, text size and alignment.
- Lyric line picker (up to six lines).
- Backgrounds: blurred cover, palette color, solid and a gallery image (copied into the
  app files directory so the draft reopens identically).
- Formats: 9:16 (1080x1920), 4:5 (1080x1350) and 1:1 (1080x1080); the preview and the
  exported PNG use the same `ShareCardRenderer` drawing code.
- Audio range picker stored in the edit model for the future video editor.
- Export panel: save to `Pictures/ssilencce` through MediaStore and share the PNG.
- One `@Serializable` edit model; the last ten edits are stored as JSON in `files/edits/`
  with their cover/gallery images in `files/edits/images/`.

## Constraints

- No Room schema change (stays v11); no new dependencies.
- New switches/options keep the existing look for users who touch nothing; the editor is
  only opened on demand.
- All rendering and file work happens off the main thread; no polling.
