# Proposal — dl-metadata (run 12)

Why: run-12 downloads need catalog metadata without any Spotify credential.
Deezer's public API covers search/track/album/playlist, ISRC, label and
covers; song.link (Odesli) supplies Spotify/YouTube Music cross-links.

What changes:

- `DeezerMusicCatalog : MusicCatalog` in `data/download` (src/main, shared
  Ktor client, no credentials): offset-paged search (tracks/albums/playlists),
  paged album/playlist track lists, `resolve()` for Spotify
  (track/album/playlist) and Deezer links.
- `SongLinkClient`: throttled (≤10 req/min) song.link lookups with a
  persistent cache keyed by Deezer id; failures degrade to null cross-links.
- `SpotifyEmbedParser`: isolated parser for the public
  `open.spotify.com/embed/...` pages (fragile by design; clear errors).
- Koin binding `MusicCatalog` → `DeezerMusicCatalog` in `MainModule`.

No Room, preference, string or UI changes in this brief.
