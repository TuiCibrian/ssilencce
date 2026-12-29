# ADR-074: Inline fullscreen lyrics inside the player view

- **Status:** Accepted
- **Date:** 2026-11-29
- **Context:** Run 6 (Musicolet-like polish) user request.

## Context

Lyrics had two presentations: a compact overlay on the player cover and a standalone full-screen
destination reached from the overlay, the player menu and Aurora navigation. Maintaining a second
route duplicated lyrics tools (editor, source picker, selection) and pulled users out of Now
Playing.

## Decision

The standalone lyrics destination is removed. The player fragment hosts a full-size Compose lyrics
surface as an overlay child of its own root view, driven by a player-scoped `lyricsFullscreen`
state. The overlay covers the cover area and player chrome, keeps progress/transport at the bottom
and handles system back. Player styles without cover lyrics open the same overlay from the lyrics
action; styles with cover lyrics keep the compact layer and expand it on demand. `nav_lyrics`
survives only as a stable ID token that the music-panel activity dispatches to the inline action.
Lyrics tools moved to the inline lyrics overflow; the lyrics editor destination (with sync and
search) is retained.

## Consequences

- No separate lyrics route to maintain; back handling and keep-screen-on are owned by the player
  fragment. All lyrics surfaces share `LyricsView`/`InlineLyricsContent`.
- The full-screen-only background effect setting was removed; full-view font-size settings now
  apply to fullscreen lyrics.
- The three default English label strings of the removed background-effect setting remain in
  `res/values/strings.xml` because existing translated locales still define them; keeping the
  defaults avoids `ExtraTranslation` lint errors without restoring the setting, its arrays or any
  control.
- Runtime visual verification is still required on a device/emulator; compile verification is green.
- On 2026-11-30 (run 7) `nav_lyrics` stopped being dispatched: the More-row and drawer `lyrics`
  entries were removed, full lyrics is reachable only from Now Playing, and the stable `nav_lyrics`
  ID remains declared with no navigation action. Older persisted customization strings containing
  `lyrics` are ignored gracefully.
