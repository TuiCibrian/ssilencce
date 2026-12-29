# Docs delta — lyric-card

Worker: `lyric-card` (run 8, backlog S2). No docs files were edited in this worktree (per
protocol); apply the bullets below with the docs-sync agent.

## docs/FEATURES.md

In **section 3. Lyrics**, replace the existing bullet:

```markdown
- **Lyric line selection** - In the inline lyrics layer (cover or fullscreen), the select-lines action enters selection mode; tap lines to toggle them (long-press also toggles in this mode), Select all, then Copy to the clipboard or Share as `text/plain` through the system chooser. Plain lyrics can also start selection with a long-press. Selection is reset when the song or resolved lyrics change. Copied text contains the main line text only (translations/transliterations are not included).
```

with the same bullet plus the card action (keep the rest verbatim):

```markdown
- **Lyric line selection** - In the inline lyrics layer (cover or fullscreen), the select-lines action enters selection mode; tap lines to toggle them (long-press also toggles in this mode), Select all, then Copy to the clipboard, Share as `text/plain` through the system chooser, or Share as card. Plain lyrics can also start selection with a long-press. Selection is reset when the song or resolved lyrics change. Copied text contains the main line text only (translations/transliterations are not included).
```

Add a new bullet after it:

```markdown
- **Lyric share card** - The selection bar's card action opens a Compose bottom sheet with a live
  preview, a 4:5 (1080x1350) / 9:16 (1080x1920) size toggle and three backgrounds: blurred cover,
  cover palette color and plain dark. The card contains up to 6 selected lyric lines (auto-sized
  to fit), the song title, artist, a small cover thumbnail and the ssilencce mark; a tenth line
  selection still renders the first 6 and adds a localized "+N more lines" note. Share stages a
  PNG in `cache/share/`, exposes it through the existing FileProvider with
  `FLAG_GRANT_READ_URI_PERMISSION` and opens the system chooser; Save to gallery inserts a PNG
  into `Pictures/ssilencce` through MediaStore scoped storage on API 29+ (the action is hidden on
  API 26-28, where no storage permission is requested). Cards older than 24 hours are deleted
  whenever a new card is written. The renderer and store live in
  `ui/component/compose/sharecard/` for reuse by the profile card and recap pages.
```

## docs/MISSING_FEATURES.md

No change needed: the current file has no lyric-card / S2 bullet. If a future revision lists
"share lyrics as an image card" as missing, remove that bullet; the card editor, both sizes,
all three backgrounds, PNG sharing, gallery save and 6-line truncation are implemented.

## docs/CODE_MAP.md

Add three entries in the `ui/component/compose/` group, after the `lyrics/` entries:

- **`sharecard/ShareCardRenderer.kt`**
  - **Purpose:** Render Compose drawing code into a PNG-ready bitmap outside a composition.
  - **Responsibilities:** create an `ImageBitmap` of the requested pixel size, draw through
    `CanvasDrawScope` with density 1 and LTR, expose a matching `TextMeasurer`, and return the
    Android bitmap; shared by the lyric card and reusable for the profile card/recap pages.
  - **Inputs:** application `Context` (font resolver), width/height, `DrawScope.(TextMeasurer)`
    content lambda.
  - **Outputs:** `Bitmap` at exactly the requested size.
  - **Dependencies:** Compose UI graphics/text, `createFontFamilyResolver`.
  - **Consumed by:** `ui/screen/lyrics/card/LyricCardSheet.kt`.
  - **Related files:** `LyricShareCard.kt`, `ShareCardStore.kt`.

- **`sharecard/ShareCardStore.kt`**
  - **Purpose:** FileProvider-backed cache staging and gallery export for share cards.
  - **Responsibilities:** write PNGs to `cache/share/` and return a FileProvider URI; delete cards
    older than 24 hours on each write; build the `ACTION_SEND` intent with
    `FLAG_GRANT_READ_URI_PERMISSION`; insert PNGs under `Pictures/ssilencce` with
    `MediaStore`/`IS_PENDING` on API 29+; report that gallery save is unavailable on API 26-28.
  - **Inputs:** `Context`, `Bitmap`, base display name, share title.
  - **Outputs:** `Uri?`, `Intent`, save success boolean, `isGallerySaveSupported()`.
  - **Dependencies:** `FileProvider`, `ContentResolver`, `MediaStore`, coroutines IO.
  - **Consumed by:** `LyricCardSheet.kt` (and future profile share cards).
  - **Related files:** `res/xml/provider_paths.xml` (`share` cache path), `ShareCardRenderer.kt`.

- **`sharecard/LyricShareCard.kt`**
  - **Purpose:** Drawing model and renderer for the lyric share card.
  - **Responsibilities:** `ShareCardAspect` (Post 1080x1350, Story 1080x1920),
    `ShareCardBackground` (CoverBlur, Palette, Dark), `LyricShareCardSpec` (max 6 lines,
    truncation note, title, artist, cover, blurred cover, palette color, app name/mark) and
    `DrawScope.drawLyricShareCard`, which draws the background, app header, auto-sized lyric
    block, optional "+N more lines" note and the cover/title/artist footer at any DrawScope size.
  - **Inputs:** spec, density-1 `TextMeasurer`; the scope size determines the output resolution.
  - **Outputs:** Compose drawing (preview and PNG use the same code path).
  - **Dependencies:** Compose graphics/text, `LYRIC_CARD_MAX_LINES`.
  - **Consumed by:** `LyricCardSheet.kt`.
  - **Related files:** `ShareCardRenderer.kt`, `ui/component/compose/lyrics/LyricsSelectionBar.kt`.

Add an entry in the `ui/screen/lyrics/` group, after `LyricsUiState.kt`:

- **`card/LyricCardSheet.kt`**
  - **Purpose:** Card editor bottom sheet for selected lyric lines.
  - **Responsibilities:** live 4:5/9:16 preview, size and background chips, truncation hint,
    artwork/blur/palette loading off the main thread (respects `disableAlbumArt`), PNG render on
    `Dispatchers.Default`, cache staging/gallery save on IO, share chooser and toast feedback.
  - **Inputs:** current `Song`, selected line texts, dismiss callback.
  - **Outputs:** Compose sheet, FileProvider share intent, MediaStore image.
  - **Dependencies:** `ShareCardRenderer`, `ShareCardStore`, `drawLyricShareCard`, `ArtworkStore`,
    `PaletteProcessor`, AuroraDesign, Preferences.
  - **Consumed by:** `ui/screen/lyrics/InlineLyrics.kt`.
  - **Related files:** `ShareCard*.kt`, `LyricsSelectionBar.kt`, `res/xml/provider_paths.xml`.

Update existing entries:

- **`ui/component/compose/lyrics/LyricsSelectionBar.kt`** — add "Share as card" to
  Responsibilities/Description: it adds the card action (image icon) and an `onShareAsCard`
  callback between Set as favorite line and Copy.
- **`ui/screen/lyrics/InlineLyrics.kt`** — add to Responsibilities: captures the selected lines
  in lyric order and opens `LyricCardSheet`, clearing the pending card when the lyrics state
  changes; the sheet keeps the selection mode active behind it.
- **`res/xml/provider_paths.xml`** — add the `share` `<cache-path>` used for card PNGs.

## AGENTS.md (condensed Repository Code Map)

In the `ui/component/compose/` paragraph, after the lyrics/... mention, add:

`sharecard/` — reusable off-screen Compose share-card renderer (`ShareCardRenderer`, density-1
`DrawScope` -> PNG), `sharecard/ShareCardStore` (FileProvider `cache/share` staging, PNG share
intent, MediaStore `Pictures/ssilencce` save on API 29+, 24 h cleanup) and `LyricShareCard`
(spec + drawing for the 4:5/9:16 lyric card with cover blur / palette / dark backgrounds).

In the `ui/screen/lyrics/` paragraph, mention that the selection bar's card action opens
`lyrics/card/LyricCardSheet.kt` (live preview, size/background switches, share/save).

## ADR-079 input (docs-sync owns the ADR)

Share cards rendering decision, for the ADR-079 section covering share cards:

- The PNG is rendered by `ShareCardRenderer` from Compose `DrawScope` code at density 1 with an
  explicit pixel size, so the same drawing function produces the scaled preview and the exported
  1080-wide PNG without duplicating layout. No `ComposeView`, WindowManager host or screenshot
  capture is involved, and rendering runs off the main thread.
- Staging uses the existing `${applicationId}.provider` FileProvider with a dedicated
  `cache-path` (`share/`); the intent grants read permission through `FLAG_GRANT_READ_URI_PERMISSION`
  and clip data. No new provider, permission or manifest component is added.
- Gallery export uses MediaStore scoped storage (`Pictures/ssilencce`, PNG, `IS_PENDING`) on
  API 29+ only; on API 26-28 the action is hidden instead of requesting `WRITE_EXTERNAL_STORAGE`.
- No Room schema change (stays v11) and no new preference keys: card options are session state.

## Decisions

- **Default card options:** 4:5 post and cover-blur background, not persisted. The brief requires
  no new settings and every new switch to keep the current look; a session-scoped editor state
  avoids adding preference keys for a single export flow.
- **Gallery save on API 26-28:** hidden rather than requesting a legacy storage permission. The
  brief explicitly allows hiding it there; the app does not otherwise request wide storage access.
- **Truncation note:** counts only the selected non-blank lines hidden beyond the first six and
  uses a plural string on the card (for example "+4 more lines"); the editor additionally shows a
  short hint when a selection exceeds six lines.
- **Album-art privacy:** if Disable album art is active, the card does not load or draw the cover
  and falls back to the dark/palette treatment (palette also falls back to the plain dark
  background).
- **App name:** the card header and the title fallback use `R.string.app_name`; debug builds
  therefore show the debug label, matching the rest of the app.
