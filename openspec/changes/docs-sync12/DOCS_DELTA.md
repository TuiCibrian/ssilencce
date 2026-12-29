# DOCS_DELTA — docs-sync12 (run 12 final documentation sync)

This worker applied the reconciled run-12 documentation directly (the brief for
docs-sync12 explicitly assigns the maintained docs, overriding the usual
"write a delta for a later docs agent" step). No code, dependency, version,
locale, test, history, metadata, contributor or top-level README file was
touched; `lib-encoder-lame/README.md` provenance is intact.

## Applied

- `docs/CODE_MAP.md` — appended "2026-12 run12 additions and integration
  updates" in the existing per-file format (Purpose / Responsibilities /
  Inputs / Outputs / Dependencies / Consumed by / Related files / Notes):
  full entries for the download contract models, `DeezerMusicCatalog`,
  `SongLinkClient`, `SpotifyEmbedParser`, `Id3v23TagCodec`,
  `Id3DownloadTagWriter`, `OnlineDownloadLyricsResolver`, the four new Room
  files, `NewPipeYouTubeMusicMatcher`, `OkHttpDownloader`,
  `LameMp3Transcoder`, `WorkDownloadManager`, `DownloadWorker` +
  notifications/receiver, both `downloadsKoinModule()` variants, both flavor
  manifests, all `:lib-encoder-lame` files (incl. `.gitignore`), and every
  `ui/screen/download/` file; grouped bullets for the seven `data/download`
  interfaces and the smaller UI files; "Updated existing entries" bullets for
  `app/build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`,
  `SsilencceDatabase` (v12), `MainModule`, `Preferences`,
  `NavigationCustomization`, `AuroraNavigation`, `MainActivity`, the settings
  downloads destination/root-row/search gating, both navigation graphs,
  `preferences_screen_downloads.xml` and the downloads strings/drawable.
- `docs/FEATURES.md` — new section 12 "Downloads (github/fdroid only)" (home/
  links, catalog search, matching/choose-version, background queue, output
  files, tags & lyrics) and the downloads clause in the Notes flavor list.
- `docs/MISSING_FEATURES.md` — Appendix A ssilencce-only downloads line
  (see Decisions; no gap removed).
- `AGENTS.md` — Tech Stack LAME line; build (:lib-encoder-lame) and flavor
  source-set sentences; `app/build.gradle.kts` + `settings.gradle.kts`
  downloads wiring; Room v12 / 16 entities / 14 DAOs in the database and
  `data/local/room/` entries; `core/model/download/` in the core/model list;
  new `data/download/` map bullet; downloads keys in the `Preferences`
  entry; database v12 + run-12 registrations in the `MainModule` entry;
  `MainActivity` share-link interception; downloads settings + `download/`
  UI entries; res entries (`ic_download_24dp`, `nav_downloads`,
  `preferences_screen_downloads`); ADR range ADR-084 -> ADR-085; layering
  stack exception (decoder/encoder libraries, ADR-070/ADR-085).
- `docs/agents/domain.md` — ADR count 84 -> 85, range ADR-001..ADR-085, and
  the ADR-085 summary sentence.
- `docs/architecture/ADR-085-in-app-downloads.md` — new ADR (085 verified as
  the next free number; ADR-084 was the last).

## Decisions

- **ROADMAP7A:** no such document exists in this repo (glob `**/*ROADMAP*`
  and grep over `docs/`, `AGENTS.md`, the dl-* deltas find nothing). The
  obsolete Spotify-credential guidance lived only in the wave-0
  `dl-contracts/DOCS_DELTA.md`; ADR-085 explicitly supersedes it (including
  its "no Room change" note, replaced by the pipeline's Room v12).
- **MISSING_FEATURES:** Musicolet has no in-app-downloads equivalent
  (`docs/MUSICOLET_FEATURES.md` has no download feature), so no Part 1/Part 2
  gap existed or closes. Recorded as ssilencce-only in Appendix A, mirroring
  the scrobbling precedent; nothing was removed.
- **Embed cap:** dl-metadata probed a 50-track SSR rendering; the later
  dl-wiring probe (200-track public playlist renders exactly 100, album
  shape verified) is the final behavior and is what the docs state
  (fail-safe limitation at/above the 100 cap).
- **song.link:** keyless access is retired upstream (401
  PUBLIC_API_ACCESS_DEPRECATED probed live, cached permanent-unavailable
  short-circuit in `SongLinkClient`). Docs state cross-links currently
  degrade to null; no key was added and no credential flow exists.
- **fixer-lint12-encoder:** no standalone doc change beyond noting the
  API 26-safe `containsKey` format reads in the `LameMp3Transcoder` entry.
- **fixer-lame-size12:** recorded in the CODE_MAP `.gitignore` entry (the
  measured +16-17 MB was in-place-rebuild ZIP padding, not encoder content);
  no ADR (diagnosis only, folded into ADR-085 consequences).
- **No runtime PASS invented:** docs state on-device extraction/transcode,
  exact fresh-build APK delta and runtime QA remain for the parent/QA pass,
  matching the worker STATUS/gate evidence actually available.

## Verification

- Source spot-checks against the integrated tree: Room v12 with 16 entities /
  14 DAOs and `MIGRATION_11_12`; no `SpotifyCatalog` or credential member
  remains in the download packages; real github/fdroid Koin bindings vs
  playstore no-ops; `src/downloads`/`src/nodownloads` source sets and
  per-flavor manifests; `:lib-encoder-lame` included and github/fdroid-only;
  NewPipeExtractor v0.27.1 in the version catalog.
- Compile gate `.orchestra/build-gate.ps1` exit 0
  (`:app:compileGithubDebugKotlin`, BUILD SUCCESSFUL).
- One focused self-review of this worker's diff: only `AGENTS.md`,
  `docs/CODE_MAP.md`, `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`,
  `docs/agents/domain.md`, the new ADR-085 and `openspec/changes/docs-sync12/`.
  No lint/assemble/device run (protocol).
