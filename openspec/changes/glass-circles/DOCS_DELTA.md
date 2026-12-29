# Docs delta — glass-circles

## Token

- **`AuroraDesign.floatingCircleSize = 56.dp`** — the single shared diameter for every floating
  Aurora glass circle. The View/XML mirror is **`@dimen/aurora_floating_circle_size` = 56dp**.
- The legacy `AuroraHeaderScroll` bridge uses the Kotlin token, sizes each action view to
  `64 x 56 dp` (8 dp wider than the painted circle) and draws the 56 dp circle centered, keeping
  the reference's 8 dp gap between adjacent circles.

## Inventory (current size → after)

| Surface | Current | After | Notes |
|---|---|---|---|
| Detail-header shuffle/search circles (`item_detail_header.xml`) | 56 dp | 56 dp via the dimen token | Largest existing glass circle; already the max. |
| Detail-header morphic play (`item_detail_header.xml`) | 80 dp cookie shape | unchanged | Not a circle. |
| Floating header action pills (`AuroraHeaderScroll`) | 48 dp action view, 40 dp painted circle | 64 x 56 dp action view, 56 dp painted circle | 58 dp Aurora app bar; 8 dp gap kept. |
| Now Playing transport (`AuroraPlayerScreen`) | volume/prev/next/equalizer 48 dp; play/pause 64 dp with a 44 dp icon | all five 56 dp token circles; play/pause icon 32 dp | 5 x 56 dp fits the transport row. |
| Fullscreen-lyrics prev/play/next (`InlineLyricsFullscreen`) | 56 / 64 / 56 dp, 30/44/30 dp icons | 56 dp token each, 30/32/30 dp icons | Same transport row. |
| Inline-lyrics ghost controls (`InlineLyrics`) | 40 dp target, 20 dp icon | 56 dp token, 24 dp icon | Ghost transparency, 60 % alpha, 12 dp gaps and 8 dp inset unchanged; content top padding 64 → 80 dp keeps the 16 dp clearance. |
| Queue header close (`QueueScreen`) | 48 dp target, 22 dp icon | 56 dp token, 24 dp icon | Title pill stays 48 dp. |
| Bottom mini player play/pause (`fragment_mini_player.xml`) | 40 dp | 56 dp token | Prev/next stay plain ~40 dp icon buttons so the title keeps its width; 24 dp play icon; 70 dp bar. |
| Mini-player dialog play (`MiniPlayerScreen`) | 56 dp | 56 dp token | No visual change. |
| Folder play-all circle (`FolderPlayAllRow`) | 48 dp, 26 dp icon | 56 dp token, 28 dp icon | Wave-2 play-all-header will reuse the token. |
| Player action row (`AuroraPlayerScreen.PlayerAction`) | 48 dp targets, 21–24 dp icons | unchanged | Seven inline icon actions share the row; no circular glass surface. |
| Queue row overflow (`QueueScreen`) | 48 dp target, 30 dp rounded square | unchanged | Inline row action, not a circle. |
| Queue locate pill and queue title pill | pills | unchanged | Not circles. |
| Bottom search pill (`QuickSearchBar`) | 48 dp pill, 40 dp clear action | unchanged | Pill and inline action. |
| Home section More (`item_suggestion.xml` / `HomeAdapter`) | 40 dp filled icon button in a 48 dp header row | 56 dp token; Aurora header guideline 48 → 56 dp | Legacy appearances keep 40/48; the button is the circular “More” action in each home section header. |
| Drawer edit remove (`AuroraNavigation`) | 40 dp circular target | unchanged | Edit-mode row action, not floating. |
| Lock-screen transport (`LockScreenPlayerScreen`) | 68 dp play, 52 dp actions | unchanged | Full-screen lock-screen player, outside the Aurora glass shell. |
| Cover play overlays (`item_card`, `item_grid`, `item_playlist`) | ~40 dp filled icon button | unchanged | Content-bound cover action, not a floating glass circle. |
| More menu (`AuroraMoreMenu`) | 238 dp rounded card | unchanged | No circle. |
| Home action tiles (`AuroraHomeActions`) | 38 dp rounded squares | unchanged | Not circles. |
| Color swatches, setup/about/empty containers | 36–68 dp | unchanged | Not floating buttons. |

## Decisions

- **56 dp is the largest existing *glass* circle** (the detail-header action buttons) and fits
  the 58 dp Aurora app bar with a hairline gap. The 64 dp Now Playing play/pause and 68 dp
  lock-screen play are primary transport controls (plain/filled), not glass circles; the Now
  Playing one is normalized to the token, the lock-screen one is outside the Aurora shell.
- **The player action row stays 48 dp.** It has seven inline icon targets in one width-constrained
  row and no circular glass surface; growing them to 56 dp would push the last action off-screen.
- **Pills and inline row actions are unchanged** (queue locate/title, bottom search, queue row
  overflow, drawer edit remove) because the brief targets floating circles. The home section
  “More” circle is included (40 → 56 dp in Aurora) because it is the floating circular More
  action in each section header; legacy appearances keep 40/48.
- **Sizing only:** colors, glass fill/stroke, ghost transparency, labels, behavior, preferences,
  strings and Room schema are unchanged. No new ADR.

## docs/FEATURES.md

Add after the **Aurora motion** bullet (section 9):

- **Aurora floating circles** — Every floating circular glass control shares the 56 dp
  `AuroraDesign.floatingCircleSize` token (mirrored by `@dimen/aurora_floating_circle_size` for
  View surfaces): the floating header action pills, detail-header shuffle/search circles, Now
  Playing transport circles (volume, previous, play/pause, next, equalizer), fullscreen-lyrics
  transport, inline-lyrics ghost controls, queue header close, folder play-all and the bottom
  mini-player play/pause. The legacy header bridge sizes its action
  views from the token and keeps an 8 dp gap between the painted circles; the Aurora home
  section “More” button grows to 56 dp with a 56 dp header guideline, generic icons are 24 dp,
  play-all is 28 dp and the primary play/pause is 32 dp. Pills and inline row actions (queue
  locate/title, bottom search, player action row, queue row overflow, drawer edit remove) are
  unchanged; primary transport buttons outside the Aurora glass shell (lock screen, mini-player
  dialog) keep their own sizes.

## docs/CODE_MAP.md

Add one bullet at the end of the run-7 section:

- `ui/theme/AuroraDesign.kt`, `res/values/dimens.xml`, `ui/theme/AuroraHeaderScroll.kt`,
  `ui/screen/player/aurora/AuroraPlayerScreen.kt`, `ui/screen/lyrics/InlineLyrics.kt`,
  `InlineLyricsFullscreen.kt`, `ui/screen/queue/QueueScreen.kt`,
  `ui/screen/library/folders/FolderPlayAllRow.kt`, `ui/screen/miniplayer/MiniPlayerScreen.kt`,
  `ui/adapters/HomeAdapter.kt`, `res/layout/fragment_mini_player.xml`,
  `res/layout/item_detail_header.xml` — glass-circles: one 56 dp
  `AuroraDesign.floatingCircleSize` token (dimen mirror `aurora_floating_circle_size`) unifies
  the floating Aurora glass circles; the legacy header bridge sizes its action views to
  `64 x 56 dp` and paints the 56 dp circle with an 8 dp gap, the Aurora home section “More”
  button grows to 56 dp with a 56 dp header guideline, while generic icons are 24 dp, play-all
  28 dp and the primary play/pause 32 dp. The inline player action row, pills, inline row
  actions and the lock-screen player keep their existing sizes.

Then update these existing entries:

- `ui/theme/AuroraDesign.kt`
  - **Responsibilities:** Define foreground, secondary/muted text, glass/border colors, the
    shared `floatingCircleSize` 56 dp floating-circle token and matching Material 3 roles.
  - **Outputs:** Color tokens, the floating-circle `Dp` token and darkColorScheme.
  - **Related files:** `res/values/aurora.xml`, `res/values/dimens.xml`,
    `ui/theme/AuroraLegacyStyling.kt`.
- `ui/theme/AuroraHeaderScroll.kt`
  - **Responsibilities:** replace “floating glass pills (rounded, `#C716161A` with a
    `#17FFFFFF` stroke plus ripple and a soft elevation)” with “floating glass circles (56 dp
    from `AuroraDesign.floatingCircleSize`, `#C716161A` with a `#17FFFFFF` stroke plus ripple
    and a soft elevation; action views are 8 dp wider than the painted circle to keep the gap)”.
  - **Notes:** replace “Target semantics and 48 dp touch targets are preserved.” with “Action
    views are sized from the token (`64 x 56 dp`), keep at least a 56 dp touch target and
    preserve target semantics.”
- `ui/screen/lyrics/InlineLyrics.kt`
  - **Responsibilities:** replace “20 dp R2-rounded ghost icons at 60 % alpha, 40 dp touch
    targets” with “24 dp R2-rounded ghost icons at 60 % alpha, 56 dp touch targets
    (`AuroraDesign.floatingCircleSize`)”.
  - **Notes:** replace “64 dp top content padding keeps the first lyric line clear of the row”
    with “80 dp top content padding keeps the first lyric line 16 dp clear of the 56 dp row”.
- `ui/screen/lyrics/InlineLyricsFullscreen.kt`
  - **Responsibilities:** “progress/transport bar” → “progress/transport bar (56 dp
    `AuroraDesign.floatingCircleSize` transport circles)”.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt`
  - **Responsibilities:** “plain-icon transport (volume, previous, play/pause, next,
    equalizer)” → “plain-icon transport (volume, previous, play/pause, next, equalizer) with
    56 dp `AuroraDesign.floatingCircleSize` circles”.
- `ui/screen/queue/QueueScreen.kt`
  - **Responsibilities:** “Aurora header with queue selector, play/pause and position/total
    counter” → “Aurora header with queue selector, 56 dp `AuroraDesign.floatingCircleSize`
    close circle, play/pause and position/total counter”.
- `ui/screen/library/folders/FolderPlayAllRow.kt`
  - **Responsibilities:** “Compose ‘Play all’ header” → “Compose ‘Play all’ header with a 56 dp
    `AuroraDesign.floatingCircleSize` play circle”.
- `ui/screen/miniplayer/MiniPlayerScreen.kt`
  - **Responsibilities:** “Render artwork, play/pause, seek, mute feedback and Open in app.” →
    “Render artwork, 56 dp `AuroraDesign.floatingCircleSize` play/pause, seek, mute feedback
    and Open in app.”

## docs/MISSING_FEATURES.md

No change (no previously missing feature is implemented).

## AGENTS.md

In the `ui/component/compose/aurora/` paragraph, after “`ui/theme/AuroraDesign.kt`,
`AuroraMotion.kt`, `AuroraLegacyStyling.kt` and `AuroraHeaderScroll.kt` bridge monochrome
styling …”, add:

> `AuroraDesign.floatingCircleSize` (56 dp) is the single diameter for the floating Aurora
> glass circles (header pills, detail-header actions, player/lyrics play-pause, queue close,
> folder play-all and mini player); `@dimen/aurora_floating_circle_size` mirrors it for
> View/XML surfaces.

## docs/agents/domain.md

No change (no new ADR; ADR count stays the same).

## ADRs

No new ADR. This is visual sizing only and does not change an architectural decision.
