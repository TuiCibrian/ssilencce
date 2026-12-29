# DOCS_DELTA — emulator-qa-queue-fw12d (QA only; no maintained docs edited)

QA-only session: no changes to `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`,
`docs/CODE_MAP.md`, `AGENTS.md`, `docs/agents/domain.md` or ADRs. No docs edits are required
for the QA itself. Findings for the subdirector / separate fixer:

## FAIL for fixer (Case 5) — Album artists / default Artists grid CAB crash

- Deterministic crash on long-press in the default Artists grid (`only_album_artists`
  defaults true → lists album artists) or the Album artists grid; reproduced on clean
  baseline with no custom artist image:
  `java.lang.IllegalStateException: Two different ViewHolders have the same stable ID.
  Stable IDs in your adapter MUST be unique and SHOULD NOT change. ViewHolder 1:
  position=1 id=239755847265943014; ViewHolder 2: position=0 id=239755847265943014;
  adapter:com.ssilencce.ui.adapters.artist.ArtistAdapter, layout GridLayoutManager`.
- Root cause trace: `RealArtistRepository.splitIntoAlbumArtists` gives untouched
  album-artist groups the album's `artistId`; both `Alpha Album Artist` (songs 345/346) and
  `Alpha Artist` (songs 334/335) resolve to MediaStore artist id `239755847265943014`.
  `ArtistAdapter` sets stable ids true → duplicate stable IDs; long-press selecting the
  card calls `notifyDataSetChanged`/layout and RecyclerView throws. Blocks the row/grid CAB
  artist-image actions on those lists; detail overflow works. Evidence:
  `runtime/verify/results/run12-fw12d/queue/evidence/case5-crash-*.txt`,
  `screenshots/case5-12-album-artist-longpress-crash.png`.

## Decisions / interpretations recorded

- `General theme` / `Material You` / `Pure Black` preferences are disabled while Aurora
  Glass is enabled (`PreferencesScreenFragment.kt:545`); Light / Dark / Pure Black (AMOLED)
  queue-selection checks were therefore run in the classic UI with Aurora Glass off, plus
  Aurora Glass default and Aurora AMOLED pure black (Customize UI).
- The Aurora drawer has no artist-image surface (only category rows + profile avatar), so
  immediate-refresh checks covered Home rail, Artists/Album artists grids and artist detail.
- Duplicate queue rows are not creatable through Add to queue/Play next (existing copies are
  moved); they were created via Queues manager Merge with `Skip duplicate songs` off
  (`Q5 Sync` into `Alpha Album` → `[334,335,334,335]`), matching the legacy/restored-data
  duplicate case the `(song.id, occurrence)` key handling covers.
- Queue switch frames show one alpha-0 blank frame from the intentional shown-queue fade and
  intermittent red borders from the debug-only StrictMode `penaltyFlashScreen()`; neither is
  an order/stale-row defect.
