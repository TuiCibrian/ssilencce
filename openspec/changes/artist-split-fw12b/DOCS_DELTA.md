# DOCS_DELTA — artist-split-fw12b

## docs/FEATURES.md
In the multi-value tags bullet (Library section), replace "opt-in … default off" wording with:
"- **Multi-value tags** — Artist / album artist / composer / genre tags containing a selected
separator are split into separate library entries and statistics credits (a song by
`A; B` counts once for A and once for B). Splitting is ON by default for all four fields with
semicolon as the default separator; an absent setting means on, explicit choices are kept.
Single-line surfaces display multi-value artists joined with `, ` (display-only)."

## docs/CODE_MAP.md
- `core/model/TagSplitPolicy.kt` — Responsibilities += "`joinedForDisplay()` (`, `-join for
  single-line display) and `joinForWriting()` (first configured separator, `; ` default for
  downloads)".
- `util/Preferences.kt` — Notes: "`tagSplitSettings` treats an absent `tag_split_*` key as
  enabled (default-on for fresh and untouched installs); stored values are preserved;
  `tag_split_separators` still defaults to semicolon-only."
- `res/xml/preferences_screen_library.xml` — the four `tag_split_*` switches now
  `defaultValue="true"`.
- `data/local/room/PlayEventDao.kt` — add `distinctArtistNames()` and `allArtistFirstPlays()`
  raw-name queries used for Kotlin-side split expansion.
- `data/local/repository/SmartRepository.kt` — Notes: artist play stats expand SQL
  `GROUP BY artist_id`/`artist_name` rows over split names in Kotlin on IO (raw fetch bounded
  to 4× the 100-row cap, cached splits); split parts resolve via synthetic split artist ids.
- `data/local/profile/ListeningInsightsStore.kt` — discoveries, distinct-artist counts
  (lifetime + year achievements) and `artistFirstPlayed` are split-expanded in Kotlin.
- `ui/screen/profile/ProfileStatistics.kt` — `rankedArtists`/`rankedGenres`/`rankedAlbums`/
  `favorites` take a `TagSplitSettings` snapshot (default no-split): per-part play-count and
  cover credits, `, `-joined album artist label.
- `extensions/media/ArtistNameExt.kt` — `String.displayArtistName()` display-joins split
  values with `, ` when artist/album-artist splitting is enabled.
- `data/model/Song.kt` — `toMediaItem()` artist/album-artist metadata is display-joined
  (notifications, Android Auto, Cast).
- `playback/PlaybackService.kt` — widget `PlaybackState.currentArtist` uses the display join.
- `data/download/Id3DownloadTagWriter.kt` — TPE1 joins artists with the configured separator
  (`TagSplitPolicy.joinForWriting`, default `; `) in both write and verify.

## docs/MISSING_FEATURES.md
No changes (no Musicolet gap closed/opened by this change).

## docs/agents/domain.md / ADR
No new ADR. Default-on splitting is a behavior/defaults change within the existing
multi-value-tags design (TagSplitPolicy), not an architectural decision; Room stays v12.

## Decisions
- Absent key = enabled: fresh installs and existing users who never touched the four
  switches get splitting on; any explicitly stored on/off value is preserved (checked via
  `SharedPreferences.contains`). Separator default was already semicolon-only and is unchanged.
- Full credit: a multi-value song credits its full play count to EACH split part (counts may
  sum above the event total; `totalPlayCount` denominators are unchanged). Part first-play =
  the raw joined name's earliest recorded play.
- SQL groups are fetched at 4× the display cap before Kotlin expansion (bounded by distinct
  artists, cached splits, IO only) so split rows can still fill the top 100.
- `ShuffleManager` most-played artist/album-artist weighting and `ShuffleGroupKeyPolicy`
  grouping keys are intentionally unchanged: they are relative playback heuristics, not
  counts or displays, and keeping the joint act as one group preserves queue behavior.
- Display join lives in `String.displayArtistName()` plus `Song.toMediaItem` metadata and the
  widget state; `resolvedArtistName()` stays raw for internal identity/navigation. When the
  user disables artist+album-artist splitting, display shows the stored string as-is.
- Downloads TPE1 now uses the configured separator (default `; `) instead of `/`; verify()
  uses the same join. Review & edit multi-select joining is owned by dl-pick-fw12b.
