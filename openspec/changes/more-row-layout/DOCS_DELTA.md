# Docs delta — more-row-layout

## Changed files

- `app/src/main/java/com/ssilencce/ui/component/compose/aurora/AuroraNavigation.kt`
- `app/src/main/res/drawable/ic_queue_24dp.xml` (new)
- `app/src/main/res/layout/fragment_expressive_player.xml`
- `app/src/main/res/layout-land/fragment_expressive_player.xml`
- `app/src/main/res/layout/fragment_gradient_player.xml`
- `app/src/main/res/layout-land/fragment_gradient_player.xml`
- `app/src/main/res/layout/fragment_m3_player.xml`
- `app/src/main/res/layout-land/fragment_m3_player.xml`
- `app/src/main/res/xml/preferences_screen_playback.xml`
- `app/src/main/res/menu/menu_media_selection.xml`
- `app/src/main/res/menu/menu_now_playing.xml`
- `app/src/main/java/com/ssilencce/ui/screen/player/aurora/AuroraPlayerScreen.kt`
- `app/src/main/java/com/ssilencce/ui/screen/lockscreen/LockScreenPlayerScreen.kt`
- `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt`
- `app/src/main/java/com/ssilencce/ui/screen/queue/QueuesFragment.kt`
- `app/src/main/java/com/ssilencce/core/model/action/NowPlayingAction.kt`
- `app/src/main/java/com/ssilencce/core/model/action/QuickAccessAction.kt`
- `app/src/main/java/com/ssilencce/core/model/action/QueueClearingBehavior.kt`
- `app/src/main/java/com/ssilencce/core/model/CategoryInfo.kt`
- `app/src/main/java/com/ssilencce/core/model/navigation/NavigationCustomization.kt`

## docs/CODE_MAP.md

In the `ui/component/compose/aurora/AuroraNavigation.kt` **Notes**, replace:

> The ribbon divides the available width by the enabled entry count (minimum five slots), so the
> restored six entries fit.

with:

> Both navigation rows divide the available width by the actual enabled entry count: one to six
> entries get equal full-width slots with centered icons (the default four-entry More row fills the
> width under the six-entry ribbon), and only a row with more than six entries scrolls horizontally
> with six visible slots. An empty row is skipped without dividing by zero.

In the `ui/screen/queue/QueueScreen.kt` **Notes**, append:

> The queue header, the named-queue manager entry and the manager dialog use the dedicated
> `ic_queue_24dp` stack-of-cards glyph; playlist rows and actions keep the music-list
> `ic_queue_music_24dp` glyph.

## docs/FEATURES.md

In section 9, append to the **Aurora appearance** bullet:

> The expanded secondary row gives its one to six entries equal shares of the full width with
> centered icons, so the default four entries (search, artists, playlists, settings) fill the row
> under the six-entry ribbon; only more than six entries scroll horizontally.

Add a new bullet in section 9 after **Aurora appearance**:

> - **Queue and playlist icons** — Queues use the original R2-style `ic_queue_24dp` stack-of-cards
>   glyph (three offset rounded cards with 2.2 dp rounded strokes, front fill-only play triangle) in the Aurora
>   ribbon and drawer, the queue screen and manager dialog, the Queues browser, the
>   Aurora/expressive/gradient/M3 player queue buttons (portrait and landscape), the lock-screen
>   player, Now Playing/quick-access/category queue entries, queue clearing, the queue overflow
>   menus and the Classic "Up next list" preference. Playlists keep the music-list
>   `ic_queue_music_24dp`/`icon_playlist` glyph in playlist rows/dialogs and add-to-playlist
>   actions, so queues and playlists are visually distinct.

## docs/MISSING_FEATURES.md

No changes (layout correction and icon distinction of existing features).

## docs/agents/domain.md

No changes (no new ADR; ADR count unchanged).

## AGENTS.md

Append to the `ui/component/compose/aurora/` code-map bullet:

> The More row gives its one to six entries equal full-width slots with centered icons and scrolls
> only beyond six; queue entries use the dedicated `ic_queue_24dp` stack glyph while playlists keep
> the music-list icon.

## Decisions

- Fixed-mode slot width uses the exact full-width share without a 48 dp floor: the explicit
  decision requires equal shares for one to six entries and no scrolling in that range. The floor
  remains only for the scrolling case (more than six entries).
- `menu_media_selection.xml` was audited by meaning: both play-next and add-to-playing-queue use
  the queue glyph; add-to-playlist keeps the playlist glyph.
- The new icon is drawn from primitives; no Musicolet vector path or code was copied. Every stroked
  part uses the shared 2.2 dp weight; the small play triangle is a pure filled glyph with no separate
  outline, so it introduces no second stroke weight.
- No build/lint was run: the shared gate is frozen until both run-7 owners report READY.
