# dl-contracts2

## Why

Run 12 CONTRACT REVISION 2 changed the metadata source: no Spotify Web API and no
keys anywhere — metadata comes from the public Deezer API, cross-linked through
song.link (Odesli). The integrated run-12 wave-0 contract still exposes a
credential-bearing `SpotifyCatalog` interface and a `DownloadTrackMetadata`
without the Deezer/YouTube Music cross-link fields that every later download
brief codes against.

## What Changes

- Rename `SpotifyCatalog` to `MusicCatalog` (file `SpotifyCatalog.kt` →
  `MusicCatalog.kt`), drop every credential method/member
  (`hasCredentials`, `setCredentials`, `clearCredentials`, `testCredentials`),
  and update its KDoc to the Deezer + song.link model.
- Add `deezerId`, `deezerUrl` and `youtubeMusicUrl` (all nullable, default
  null) to `DownloadTrackMetadata`; `spotifyId`/`spotifyUrl` stay nullable
  (already nullable in the integrated contract) and its KDoc is updated.
- No logic, strings, preferences, Koin binding or Room changes: the wave-0
  Koin placeholders never referenced `SpotifyCatalog` (it was deliberately
  unbound), so there is nothing to rename there.
