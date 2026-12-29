# dl-fixes-fw12c — DOCS_DELTA (run 12 fix wave 3)

Scope: downloads fixes (1) YouTube links/extraction, (2) review/form landing
state, (3) failed/cancelled rows + stale stages, (4) actionable failures +
logging, (5) ID3 tag conventions / English genres / composer. Room stays v12
(no schema change); no credentials; playstore stays on the no-op module.

## Root causes found

1. **YouTube links (`https://youtu.be/___5em4BNjg`, `H5eOMgssfbU`)**
   - `WorkDownloadManager.enqueueYouTube` keyed the job by
     `"yt-" + trackKey(metadata)`, which ignores the video id. Both links
     resolve to the same title/artist/album metadata ("Porta" / "Me dejo la
     piel"), so submitting the second link hit the same primary key and
     `DownloadJobDao.insert` (INSERT IGNORE) silently dropped it; re-submitting
     a failed/cancelled link equally did nothing.
   - Retries reused poisoned extraction state: `streamInfoCache` was never
     invalidated, `audioStream` reused the cached `StreamInfo`, and
     NewPipeExtractor's static player-JS/throttling caches
     (`YoutubeJavaScriptPlayerManager`) were never cleared. One stale player
     / throttled URL (HTTP 403) made every retry for that video reuse the same
     cached info until process restart.
   - `boundedCall` waited for the extractor future with `future.get` on the
     caller thread; link resolution (`DownloadsViewModel.resolveYouTubeLink`)
     and preview both start on `Dispatchers.Main`, freezing/ANR-ing the UI
     while YouTube page fetch + Rhino deciphering ran.
   - URL/id parsing was duplicated in two partial regexes/splitters
     (`NewPipeYouTubeMusicMatcher.extractVideoId`, `WorkDownloadManager.
     extractVideoId`) that missed several shapes (notably youtube-nocookie,
     arbitrary query parameter order, scheme-less/shared text); the manifest
     VIEW filters only listed Spotify/Deezer hosts, so opening youtu.be /
     youtube.com / music.youtube links never routed to the app.
   - `OkHttpDownloader` inherited the app-wide OkHttp interceptors (which
     append `Content-Type: application/json; charset=utf-8` to every request,
     including YouTube GET/POST) and the shared disk cache.
   - `proguard-rules.pro` kept Rhino/timeago patterns but not
     `org.schabi.newpipe.extractor.**` in release builds.
2. **Review & edit landing after cancel**: clearing the draft/YouTube form was
   only persisted by the 600 ms debounced collector inside `viewModelScope`.
   Cancelling then leaving the destination (or process death) cancelled the
   collector before the `null` snapshot was written, so the old
   `download_review_snapshot.json` kept restoring the Review & edit sheet.
   Back from the YouTube form additionally never cleared `youtubeResolution`
   (the snapshot kept restoring `DownloadsPage.YouTubeForm`).
3. **Failed/cancelled shown as downloading**: `downloadsJobFor` treated
   `Failed` as a non-finished stage (and fell back to finished jobs such as
   `Cancelled`); both `DownloadsSearch`/`DownloadsDetail` presence fallback
   (`job?.let { Queued }`) and `DownloadsPresenceAction`'s `presence == Queued
   || job != null` branch rendered a spinner for any non-null job. Persisted
   active stages left by a dead/paused host were never normalized.
4. **Actionable errors**: failure codes existed but no-match/extraction/network
   shared one string, failed queue rows had no diagnostics action, and several
   catch blocks swallowed the root exception without logging (matcher
   search/resolve/stream/fast-path, transcoder failure, tag verify/cover
   fetch, worker host failure, pipeline generic failure).
5. **Tag conventions**: `TPE2` was written raw, `TCOM` was never written (no
   composer field), each field used its own separator logic; Deezer API calls
   sent no `Accept-Language`, so album genres came back localized (e.g.
   "Alternativo" instead of "Alternative"); the shared 4-day Deezer HTTP cache
   could keep a localized album response.

## Changes / contract additions

- `core/model/download/DownloadTrackMetadata.kt` — new defaulted
  `composer: String? = null`; new `DownloadEditedField.COMPOSER`;
  `withCatalogEnrichment` respects edited/cleared composer.
- `data/download/DownloadManager.kt` — new `suspend fun
  reconcileActiveStages()`. `src/nodownloads` no-op implements it as a no-op.
- `data/download/YouTubeMusicMatcher.kt` — new default method
  `fun clearExtractionCache() {}`.
- New `app/src/downloads/java/com/ssilencce/data/download/YouTubeUrlParser.kt`
  — single all-shape YouTube parser (`extractVideoId`,
  `canonicalWatchUrl`, `canonicalMusicUrl`); accepts youtu.be (incl.
  `?si=`/fragments), youtube.com/www./m./music./youtube-nocookie.com,
  `/watch?v=` with `list`/`start_radio` in any query order, `/shorts/`,
  `/embed/`, `/live/`, `/v/`, `/e/`, scheme-less links, shared text and bare
  ids; ids keep leading `_`/`-`.
- `NewPipeYouTubeMusicMatcher.kt` — uses `YouTubeUrlParser`; `boundedCall`
  runs its wait on `Dispatchers.IO`; `streamInfo` retries once after
  `clearExtractionCache()` (clears stream cache +
  `YoutubeJavaScriptPlayerManager.clearAllCaches()`); `audioStream` forces a
  fresh `StreamInfo`; failures log root exceptions with tag `YouTubeMatcher`.
- `OkHttpDownloader.kt` — derived OkHttp client clears inherited interceptors
  and disk cache; keeps raised timeouts/callTimeout.
- `WorkDownloadManager.kt` — YouTube job id is `yt-v-<videoId>` (fallback
  `yt-<trackKey>`); `insertOrRevive` upserts a fresh row for existing
  Failed/Cancelled/Skipped/stale-Done ids (keeps Done/Skipped rows whose file
  is still in the library); extraction cache cleared on failed
  Matching/Downloading attempts and retries; `reconcileActiveStages()`
  re-hosts/resumes runnable jobs or resets orphaned active stages to
  `Queued` when paused/Wi-Fi-blocked/host-lost; root exceptions logged with
  `TAG = "WorkDownloadManager"`; `DownloadFailure` carries `cause`.
- `DownloadWorker.kt`, `LameMp3Transcoder.kt`, `Id3DownloadTagWriter.kt`
  — root exceptions logged with tags (`DownloadWorker`, `LameMp3Transcoder`,
  `DownloadTagWriter`); `OnlineDownloadLyricsResolver` already logged
  (`DownloadLyrics`).
- `app/src/downloads/AndroidManifest.xml`, `app/src/github/AndroidManifest.xml`
  — VIEW filter adds youtu.be, youtube.com, www.youtube.com, m.youtube.com,
  music.youtube.com, youtube-nocookie.com, www.youtube-nocookie.com.
- `app/proguard-rules.pro` — `-keep class org.schabi.newpipe.extractor.** { *; }`.
- `Id3DownloadTagWriter.kt` — `TPE1`, `TPE2`, `TCOM`, `TCON` all joined with
  the configured multi-value separator via one helper (split with configured
  separators, `TagSplitPolicy.joinForWriting`, default `"; "`); `TCON` real
  genre only (legacy markers filtered), English catalog genres; lyrics status
  remains only `TXXX:LYRICS_STATUS` (ID3v2.3) written by `Id3v23TagCodec`;
  read-back `verify` checks TPE1/TPE2/TCOM/TCON/TXXX/APIC.
- `DeezerMusicCatalog.kt` — `Accept-Language: en` on every Deezer request;
  album detail requests send `Cache-Control: no-cache` so localized cached
  responses cannot leak in; composer extracted from contributor roles
  (`composer`/`writer`/`author`/`lyricist`, excluded from TPE1 artists).
- `DownloadsViewModel.kt` — immediate ordered snapshot persistence helpers;
  `dismissReview` / `goHome` / `goBack` / `goBack` from YouTubeForm /
  successful `enqueueYouTubeForm` clear pending review/form state and persist;
  `ytComposer` + review `composer`; `downloadsJobFor` prefers active/NeedsChoice
  and returns latest Failed, `finishedStages` includes Failed; `isYouTubeLink`
  host-based; `extractDownloadUrl` accepts scheme-less YouTube links and
  strips wrapping punctuation; `onScreenShown()` calls
  `reconcileActiveStages()`.
- `DownloadsDraftSnapshot.kt` — ordered channel writer on an independent IO
  scope (`enqueueWrite`, suspending `writeNow`) so clearing cannot be lost to
  ViewModel cancellation; snapshot adds `ytComposer` and
  `ytCreateArtistFolder`.
- `DownloadsReviewEdit.kt`, `DownloadsYouTubeForm.kt` — Composer field;
  `DownloadsScreen.kt` — `LaunchedEffect(viewModel) { onScreenShown() }`;
  `DownloadsSearch.kt`, `DownloadsDetail.kt`, `DownloadsComponents.kt` —
  failed jobs show Retry, cancelled/finished rows fall through to Download,
  active presence only for active/NeedsChoice jobs;
  `DownloadsQueue.kt` — category short reasons + "Copy details" clipboard
  action (`buildDownloadErrorDetails`).
- `res/values/strings.xml` (English only, next to related keys):
  `downloads_field_composer`, `downloads_error_network`,
  `downloads_error_no_match`, `downloads_error_extraction`,
  `downloads_error_storage_write`, `downloads_copy_details`,
  `downloads_error_details_copied`. Old `downloads_error_match` /
  `downloads_error_download` keys kept in place.

## Decisions

- YouTube job id keyed by video id; old `yt-<trackKey>` rows remain valid
  (they are terminal and can be cleared; a fresh submit creates the new id).
- `enqueue*` revives a terminal row with the same id instead of insert-ignore
  dropping the request; Done/Skipped rows whose output file still exists stay
  untouched (only missing-file Done or changed-destination Skipped revive).
- Reconciliation leaves runnable active jobs in place so the pump resumes
  from the persisted stage; it only normalizes orphaned active stages to
  `Queued` when paused, Wi-Fi-blocked or host-lost (partial cache files stay
  so Range download resumes) and always heals the host gate + host schedule
  when not paused.
- Failure reasons are UI-derived from the persisted stable codes (no schema
  change): network=`download_failed`, no match=`match_failed`,
  extraction=`invalid_youtube_url`/`no_audio_stream`, encode=
  `transcode_failed`, storage=`storage_access_required`/
  `library_write_failed`, tag=`tagging_failed`/`cover_fetch_failed`/
  `tag_writer_unavailable`; details copy includes title/artists/album/job
  id/source/stage/error/reason/YouTube watch URL/output path/created time
  (never stream URLs or headers).
- Multi-value tag separator uses `Preferences.tagSplitSettings` (first
  configured separator; semicolon renders `"; "`, default). English genre
  names come from Deezer's `Accept-Language: en`; album detail requests skip
  the shared cache to avoid stale localized responses.
- Composer is an editable Review & edit / YouTube form field and is filled
  from Deezer composer-like contributor roles when present; blank writes no
  `TCOM`.
- `OkHttpDownloader` strips the shared app interceptors/cache on its derived
  client instead of changing the app-wide Ktor client (avoids app-wide risk).
- Release R8 keeps the whole `org.schabi.newpipe.extractor.**` tree so all
  URL/player/protobuf paths behave like debug.
- Metadata-only verification was used for item 1 (no emulator/device lease
  for this worker): compiled `YouTubeUrlParser` passed all URL shapes
  (youtu.be, watch with `v`/`list`/`start_radio`/`si`, m./music., shorts,
  embed, live, v, youtube-nocookie, shared text, bare ids with `_`/`-`,
  negative non-YouTube hosts); a JVM NewPipeExtractor 0.27.1 probe resolved
  titles/durations/audio-stream lists for both user links without downloading
  them. No full download of `___5em4BNjg` or `H5eOMgssfbU` was performed.

## Verification

- `scripts/ktlint.ps1` format / ktlint-cli 1.8.0 on every touched Kotlin file
  (exit 0).
- `.orchestra/build-gate.ps1` green for all three flavors on final sources:
  `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin` (one daemon OOM retry on fdroid due to
  parallel workers, then exit 0). No lint/assemble/emulator runs.
- Parser + metadata-only NewPipe probe described above (item 1); no device use.

## Suggested doc bullets for docs-sync

### `docs/CODE_MAP.md`

- Add `app/src/downloads/java/com/ssilencce/data/download/YouTubeUrlParser.kt`
  — shared YouTube URL/id parser for all link shapes (youtu.be, youtube.com/
  www./m./music./youtube-nocookie, watch?v with list/start_radio, shorts,
  embed, live, v, scheme-less, shared text, bare ids incl. leading `_`/`-`);
  canonical watch/music URL builders; consumed by `NewPipeYouTubeMusicMatcher`
  and `WorkDownloadManager`.
- Update `NewPipeYouTubeMusicMatcher.kt`: `boundedCall` waits on
  `Dispatchers.IO`; extraction retries once after `clearExtractionCache()`
  (stream cache + NewPipe player/throttling caches); `audioStream` always
  fresh; root exceptions logged with `YouTubeMatcher`.
- Update `OkHttpDownloader.kt`: derived client strips shared app interceptors
  (JSON Content-Type) and disk cache; 15/20/20 s timeouts + 60 s callTimeout.
- Update `WorkDownloadManager.kt`: YouTube job id `yt-v-<videoId>`;
  `insertOrRevive` revives terminal same-id jobs; `reconcileActiveStages()`;
  extraction cache cleared on failed attempts; root-exception logging with
  `WorkDownloadManager`; `DownloadFailure` carries cause.
- Update `DownloadManager.kt` (`reconcileActiveStages`), `YouTubeMusicMatcher.kt`
  (`clearExtractionCache` default no-op), `DownloadTrackMetadata.kt`
  (`composer`, `DownloadEditedField.COMPOSER`), `Id3DownloadTagWriter.kt`
  (TPE1/TPE2/TCOM/TCON configured-separator joining, English genre, TXXX
  lyrics status), `DeezerMusicCatalog.kt` (`Accept-Language: en`, album
  detail no-cache, composer contributor roles), `DownloadsViewModel.kt`
  (immediate snapshot clears, YouTube form clearing, `onScreenShown`,
  composer fields, host-based `isYouTubeLink`), `DownloadsDraftSnapshot.kt`
  (ordered channel writer, new fields), `DownloadsQueue.kt` (reason categories
  + Copy details), `DownloadsComponents.kt` (Retry for failed, no spinner for
  finished rows), `DownloadsScreen.kt` (reconcile on open), `DownloadsSearch.kt`
  / `DownloadsDetail.kt` (active-only presence), `DownloadsReviewEdit.kt` /
  `DownloadsYouTubeForm.kt` (Composer field), manifests (YouTube VIEW hosts),
  `proguard-rules.pro` (keep NewPipe extractor).
- Update `LameMp3Transcoder.kt` / `DownloadWorker.kt` (tagged root-exception
  logging).

### `docs/FEATURES.md` (downloads section)

- Add: "YouTube links of every shape (youtu.be incl. `?si=`, youtube.com/
  m./music., watch with list/start_radio, shorts, embed, live, shared text)
  resolve and download reliably; extraction failures retry with fresh player
  state and YouTube jobs are keyed by video id so two links with the same
  song metadata never collide."
- Add: "Cancelling Review & edit or backing out of the YouTube form clears the
  draft immediately; Downloads opens on its home/search and the draft only
  survives genuine process recreation while open."
- Add: "Search/detail rows show Retry for a failed download and Download for a
  cancelled one (never a spinner); opening Downloads reconciles orphaned
  active stages left by a killed/paused worker."
- Add: "Failed queue rows show a short reason (network, no match, extraction,
  encode, storage permission, tag write) and a Copy details action; root
  exceptions are logged with tags."
- Add: "Downloaded MP3 tags follow the library conventions: multi-value
  TPE1/TPE2/TCOM/TCON joined with the configured separator (default `; `),
  English Deezer genre names in TCON, lyrics status only in
  `TXXX:LYRICS_STATUS`, ID3v2.3, verified on read-back; Review & edit and the
  YouTube form include an editable Composer field."

### `docs/MISSING_FEATURES.md`

- No change (no previously listed missing feature completed here).

### `docs/agents/domain.md`

- No new ADR; contract additions noted under ADR-085 amendment below.

### `AGENTS.md` (Repository Code Map)

- `data/download/` (src/downloads): add `YouTubeUrlParser` and note YouTube
  job id `yt-v-<id>`, terminal-job revive, `reconcileActiveStages`, clean
  derived OkHttp client, and NewPipe player-cache reset on failed attempts.
  Note `DownloadManager.reconcileActiveStages()`,
  `YouTubeMusicMatcher.clearExtractionCache()`, `DownloadTrackMetadata.composer`
  and the English-genre Deezer request/no-cache behavior in
  `DeezerMusicCatalog`.
- `proguard-rules.pro` root bullet: mention the NewPipe extractor keep.

### ADR (docs-sync assigns; amends ADR-085, no new ADR)

- Add: "Run-12 fw3 downloads hardening: one shared `YouTubeUrlParser` covers
  every YouTube URL shape; matcher extraction waits off the main thread,
  extracts fresh audio URLs and clears NewPipe player/throttling + stream
  caches on retry; YouTube jobs are keyed by video id and terminal jobs revive
  on re-enqueue; `DownloadManager.reconcileActiveStages()` normalizes
  orphaned active stages on screen open; draft/form snapshots are persisted
  through an ordered outliving IO channel so cancel/back clears them reliably;
  failures expose category reasons + copyable diagnostics with tagged root
  exception logging; downloaded tags join TPE1/TPE2/TCOM/TCON with the
  configured separator, use English Deezer genres via `Accept-Language: en`
  with uncached album detail, add editable composer/TCOM, and keep lyrics
  status only in `TXXX:LYRICS_STATUS` under ID3v2.3; release R8 keeps the
  NewPipe extractor tree."
