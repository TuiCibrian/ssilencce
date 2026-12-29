# dl-fixes-fw12c — Downloads fix wave 3 (run 12)

## Why

User feedback on the POCO (2026-12-15) reported five problems in the in-app
downloads flow:

1. Two YouTube links (`https://youtu.be/___5em4BNjg` and
   `https://youtu.be/H5eOMgssfbU`) could not be downloaded even though both
   videos are public, not age-restricted and 169 s long.
2. After cancelling, reopening Downloads landed on the Review & edit step
   instead of the Downloads home/search.
3. A failed/cancelled download searched again appeared as "downloading".
4. Failures had no actionable reason or diagnostics ("sometimes I get
   errors").
5. Downloaded tags did not follow the user's library conventions (multi-value
   TPE1/TPE2/TCOM/TCON joined with the configured separator, English Deezer
   genre names, lyrics status only in `TXXX:LYRICS_STATUS`, ID3v2.3).

## What Changes

- **YouTube links / extraction (item 1)**
  - New shared `YouTubeUrlParser` in the downloads source set accepting every
    public YouTube URL shape (`youtu.be` with `?si=`/fragment, `youtube.com`,
    `www.`, `m.`, `music.`, `youtube-nocookie.com`, `/watch?v=` with
    `list`/`start_radio` in any query order, `/shorts/`, `/embed/`, `/live/`,
    `/v/`, scheme-less links, shared text and bare ids including leading
    `_`/`-`); used by the matcher and the pipeline.
  - The matcher no longer blocks the main thread while waiting for the
    extractor (wait runs on `Dispatchers.IO`); extraction retries once with a
    cleared stream/player/throttling cache; `audioStream` always extracts a
    fresh URL; failures log the root exception with a tag.
  - `YouTubeMusicMatcher.clearExtractionCache()` (default no-op) is called on
    failed attempts/retries so stale player-JS/throttled URLs cannot poison
    retries.
  - `OkHttpDownloader` derives a clean client without the shared app JSON
    `Content-Type` interceptor or disk cache.
  - `youtubeJobId` keys YouTube jobs by video id (`yt-v-<id>`) so two links
    with identical metadata never collide, and terminal jobs can be revived.
  - `proguard-rules.pro` keeps `org.schabi.newpipe.extractor.**`.
  - Both manifests now accept `youtu.be` / `youtube.com` / `m.` / `music.` /
    `youtube-nocookie.com` VIEW links.
- **Review/form landing (item 2)**
  - Snapshot clearing is persisted immediately through an ordered IO channel
    that outlives the ViewModel; cancel/back/confirm on Review & edit clears
    the draft, back from the YouTube form drops the pending resolution and
    fields, and enqueueing a YouTube job clears the form before opening the
    queue. Default landing is the Downloads home.
- **Failed/cancelled rows & stale stages (item 3)**
  - `Failed` is a finished stage for job lookup; search/detail rows show Retry
    for failed jobs and download for cancelled ones, never a spinner.
  - Re-enqueueing a failed/cancelled/skipped/stale-done job revives its row
    with the fresh URL/metadata instead of insert-ignore silently dropping it.
  - `DownloadManager.reconcileActiveStages()` (called when the Downloads
    screen opens) re-hosts/resumes runnable jobs and normalizes orphaned
    active stages to queued when paused/Wi-Fi-blocked/host-lost.
- **Actionable failures (item 4)**
  - Queue failed rows show short localized reasons for network, no match,
    extraction, encode, storage/SAF permission and tag write, plus a
    "Copy details" action copying diagnostics to the clipboard.
  - Root exceptions are logged with tags across the matcher, pipeline,
    transcoder, tag writer and worker.
- **Tag conventions (item 5)**
  - `TPE1`, `TPE2`, new `TCOM` (`DownloadTrackMetadata.composer`, editable in
    Review & edit and the YouTube form, mapped from Deezer contributor roles)
    and `TCON` are joined with the configured multi-value separator (default
    `"; "`).
  - Deezer API requests send `Accept-Language: en`; album detail requests
    bypass the shared HTTP cache so English genre names (`Films/Games`,
    `Rap/Hip Hop`, `Pop`, ...) always come from the catalog.
  - `TCON` stays the real genre only; the lyrics status remains solely in
    `TXXX:LYRICS_STATUS` under ID3v2.3, verified on read-back.
