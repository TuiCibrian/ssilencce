# DOCS_DELTA — recap (run 8 wave 4, roadmap S1)

## docs/FEATURES.md — section 10 (Metadata & Info), after the "Local profile" bullet

- **Recap hub (S1)** — The profile "Year in music" card now opens a recap hub instead of a single story: the previous calendar month and the current year (year to date until December 1, the full calendar year from December 1) are featured, followed by every past month and past year that has recorded plays. Past years use the full calendar year. The hub is computed on demand from the play-event tables while it is open (no new tables, no Room version change); pausing listening history stops new play events and clearing statistics deletes the tables the recaps read, so both settings apply to the hub and the story. A zero-play featured month or year opens a one-page empty state. Each story has 8 pages (hours, top songs, top artists and top albums with album covers, new artists/discoveries, peak weekday/time, longest streak, achievements) derived from the existing play events, song/artist statistics and achievement catalog. Every page has a Share action that opens the full-screen image editor prefilled with that page through the new Recap template and the generic optional `initialEdit` launch (PNG now; the video/GIF pipeline remains owned by the edits-video feature). All work runs on IO only while a recap screen is open; there is no polling, network or background job.

## docs/CODE_MAP.md — add or update the following entries

- `core/model/profile/RecapPeriod.kt` — Recap windows and page content.
  - **Purpose:** Period identity and local-time ranges shared by the recap data layer, hub, story and image editor.
  - **Responsibilities:** `RecapScope { Month, Year }`; `RecapPeriod(scope, year, month)` with `key`, `sortKey`, `month()`, `year()`, `previousMonth()`, `currentYear()`; `RecapRange`; `RecapPeriod.range(now)` (full months, year to date until December 1, full year from December 1, full past years), `isFullYear()`; serializable `RecapStoryRow` and `RecapPageContent` (eyebrow, headline, body, detail, page label, rows).
  - **Inputs:** `ZonedDateTime`/`LocalDate` at call time.
  - **Outputs:** Period models and JSON `RecapPageContent`.
  - **Dependencies:** kotlinx.serialization, java.time.
  - **Consumed by:** `ProfileViewModel`, `ProfileRecapHubScreen`, `ProfileRecapStory`, `ProfileRecapEdits`, `ImageEdit`, `ImageEditCard`.
  - **Related files:** `ui/screen/profile/ProfileModels.kt`, `ui/component/compose/sharecard/ProfileShareCard.kt`.
  - **Notes:** No Room schema; ranges use the device zone and local calendar days.

- `data/local/room/PlayEventDao.kt` (updated) — `PlayedMonth(year, month, playCount)` and `playedMonths()` (local month grouping, newest first) feed the browsable past recap list. Existing play-event queries remain the only source for recap numbers.

- `data/local/profile/ListeningInsightsStore.kt` (updated) — `PeriodListeningOverview` and `periodOverview(start, end)` (play count, listening time, distinct songs, discoveries, played days, peak) plus `playedMonths()`. All queries run on IO and nothing is cached by the store.

- `ui/screen/profile/ProfileRecapHubScreen.kt` — Recap hub dialog.
  - **Purpose:** Featured previous month/year and browsable past months/years.
  - **Responsibilities:** Loads on open, summary cards with time/plays, empty state, paused-history note, localized period labels (`recapPeriodLabel`), 56 dp glass close circle.
  - **Inputs:** `ProfileRecapHubUiState`, load/select/dismiss callbacks.
  - **Outputs:** Compose UI and selected `RecapPeriod`.
  - **Dependencies:** `ProfileCommonUi`, `AuroraDesign`, Material3.
  - **Consumed by:** `ProfileScreen`.
  - **Related files:** `ProfileViewModel.kt`, `ProfileRecapStory.kt`.

- `ui/screen/profile/ProfileRecapEdits.kt` — Recap-to-editor prefill.
  - **Purpose:** Single generic builder of the image-editor prefill for one recap page.
  - **Responsibilities:** `recapPageEdit(page)` → `ImageEdit(songId = -1, template = Recap, format = Story, recapPage = page, title/artist hidden)`.
  - **Inputs:** `RecapPageContent`.
  - **Outputs:** `ImageEdit`.
  - **Dependencies:** `core.model.edits`, `core.model.profile`.
  - **Consumed by:** `ProfileFragment` (Share on a story page).
  - **Related files:** `ImageEditorDialogFragment`, `ImageEditCard`.

- `ui/screen/profile/ProfileRecapStory.kt` (rewritten) — Recap story reader.
  - **Purpose:** Full-screen 9:16 story of one month/year.
  - **Responsibilities:** Loads album covers through `loadRecapCoverBitmaps`, builds 8 pages (overview, top songs, top artists, top albums, discoveries, peak, streak, achievements), one-page empty state, previous/next tap zones, progress bars, TalkBack summary, Share on every page calling `onSharePage(content)`.
  - **Inputs:** `ProfileRecapReaderState`, dismiss/share callbacks.
  - **Outputs:** Compose UI; `RecapPageContent` for the editor prefill.
  - **Dependencies:** `ProfileRecapPageSpec`/`drawProfileRecapPage`, `RecapCoverBitmaps`.
  - **Consumed by:** `ProfileScreen`.
  - **Related files:** `ProfileViewModel.kt`, `ProfileShareCard.kt`.

- `ui/screen/profile/ProfileViewModel.kt` (updated) — Adds `recapHub`/`activeRecap` StateFlows, `loadRecapHub()`/`closeRecapHub()`, `openRecap(period)`/`closeRecap()`, on-demand `buildRecap(period, now, hasFavoriteLyric)` and `buildRecapHub()`; the profile card's year recap now uses the same builder. All recap work runs through `runIo` and jobs are cancelled when the hub/story closes.

- `ui/screen/profile/ProfileModels.kt` (updated) — `ProfileRecap` is period-aware (`period`, top songs/artists/albums, discoveries, peak, streak, achievements; `year`/`topSong` derived); new `ProfileRecapSummary`, `ProfileRecapHub`, `ProfileRecapHubUiState`, `ProfileRecapReaderState`.

- `ui/screen/profile/ProfileScreen.kt` / `ProfileFragment.kt` (updated) — The Year in music card opens `ProfileRecapHubScreen`; `activeRecap` composes `ProfileRecapStory`; the story Share callback launches `ImageEditorDialogFragment.show(..., initialEdit = recapPageEdit(page))` from the profile fragment.

- `ui/screen/profile/ProfileInsightsSections.kt` (updated) — The Year in music card gains the "Monthly and yearly recaps" hint and still opens the recap entry.

- `ui/component/compose/sharecard/ProfileShareCard.kt` (updated) — `ProfileRecapPageSpec(content, appName, covers)`; `drawProfileRecapPage` keeps the text layout and adds the list layout (up to five rows: album cover, title, subtitle, right-aligned play count); `measureStoryText` takes an alignment.

- `ui/component/compose/sharecard/RecapCoverBitmaps.kt` — Album cover loader for recap pages.
  - **Purpose:** Decode bounded album covers referenced by recap rows.
  - **Responsibilities:** `loadRecapCoverBitmaps(context, albumIds, sizePx = 320)` on IO, deduplicated, failures skipped.
  - **Inputs:** Context and album ids.
  - **Outputs:** `Map<Long, ImageBitmap>`.
  - **Dependencies:** `CoverProvider`, Android bitmap APIs, Coil cache behind the provider.
  - **Consumed by:** `ProfileRecapStory`, `ImageEditorViewModel`.
  - **Related files:** `ProfileShareCard.kt`.

- `core/model/edits/ImageEdit.kt` (updated) — `EditTemplate.Recap`; nullable serializable `recapPage: RecapPageContent?`. Old drafts deserialize with null and are unchanged.

- `ui/component/compose/sharecard/ImageEditCard.kt` (updated) — `ImageEditCardSpec.recapPage`/`recapCovers`; the Recap branch delegates to `drawProfileRecapPage` so the editor preview and PNG match the story.

- `ui/screen/edits/ImageEditorViewModel.kt` (updated) — Optional `initialEdit` constructor prefill, `recapCovers` state, cover/gallery/palette load from the prefilled draft and recap cover loading for prefilled/recent edits.

- `ui/screen/edits/ImageEditorScreen.kt` (updated) — The Recap template chip is shown only for recap drafts; the Text/Lines/Background/Audio panels show the recap hint (Format and Export stay available).

- `ui/screen/edits/ImageEditorDialogFragment.kt` (updated) — `show(..., initialEdit: ImageEdit? = null)` serializes the generic prefill in its arguments; a prefill can launch without a song. Existing callers are unchanged.

- `MainModule.kt` (updated) — The `ImageEditorViewModel` factory reads its three positional parameters and the optional `initialEdit` from `ParametersHolder`.

- `res/values/strings.xml` (updated) — Recap hub/story strings and the `profile_recap_streak_days` plural, plus `edit_template_recap` and `edit_recap_hint`.

## docs/MISSING_FEATURES.md

- No change: listening recaps were not listed as a missing feature.

## docs/agents/domain.md

- No ADR count change.

## ADR

- No new ADR: the recap hub is a read-only feature layer over existing play-event tables, prefs and the existing image editor; no schema, dependency, playback, navigation or packaging decision.

## Decisions

- The featured monthly recap is the literal completed previous calendar month. If it has no plays, the hub card shows the empty summary and the story opens a one-page empty state; this covers the empty-month acceptance state.
- Past lists contain only periods with recorded plays (newest first) so the hub cannot grow into an unbounded run of empty months. Past years use the full calendar year; the current year uses year-to-date until December 1 and the full calendar year from December 1.
- Achievements are evaluated with the existing catalog against the selected period's metrics (same rule as the previous year story). Monthly pages therefore usually show locked achievements; this keeps a single achievement definition.
- The streak page shows the longest run of consecutive days with plays inside the selected period; the profile header keeps its current-streak definition.
- The story pages are: hours, top songs, top artists, top albums, new artists/discoveries, peak weekday/time, longest streak and achievements. Top lists show up to five album covers; discoveries show artist names with their "Since" date.
- Share is generic, not a recap-only editor: `ImageEdit.recapPage` + `EditTemplate.Recap` + the optional `initialEdit` launch. The recap worker adds no export, audio, GIF or video code; the image editor keeps owning them.
- The hub replaces the direct story entry from the Year in music card. Its only visual change on the card is the one-line "Monthly and yearly recaps" hint; no new switch was added.
- Pause listening history and Clear statistics need no extra state: recaps read only `PlayEventEntity`/`PlayCountEntity`, paused plays are never recorded, and clearing statistics deletes both tables.

## Shared API for dependent workers (share-edits / edits-video merge)

- `com.ssilencce.core.model.profile.RecapPeriod` (`RecapScope`, `RecapRange`, `range(now)`, `isFullYear`), `RecapStoryRow`, `RecapPageContent` (all serializable except the period).
- `com.ssilencce.data.local.room.PlayedMonth` + `PlayEventDao.playedMonths()`; `ListeningInsightsStore.periodOverview(startMillis, endMillis)` + `playedMonths()`.
- `com.ssilencce.ui.screen.profile.ProfileViewModel`: `recapHub: StateFlow<ProfileRecapHubUiState>`, `activeRecap: StateFlow<ProfileRecapReaderState?>`, `loadRecapHub()`, `closeRecapHub()`, `openRecap(period)`, `closeRecap()`.
- `com.ssilencce.ui.screen.profile.ProfileRecapHubScreen(state, onLoad, onSelectPeriod, onDismiss)` and `recapPeriodLabel(period)`.
- `com.ssilencce.ui.screen.profile.recapPageEdit(page, id = UUID.randomUUID().toString()): ImageEdit` — the only recap prefill builder.
- `com.ssilencce.ui.component.compose.sharecard.ProfileRecapPageSpec(content, appName, covers)` + `DrawScope.drawProfileRecapPage(spec, textMeasurer)`; `loadRecapCoverBitmaps(context, albumIds, sizePx)`.
- `com.ssilencce.core.model.edits`: `EditTemplate.Recap`, `ImageEdit.recapPage: RecapPageContent?`.
- `ImageEditorViewModel(context, store, song, allLyricLines, initialSelectedLines, initialEdit: ImageEdit? = null)`; `ImageEditorDialogFragment.show(fragmentManager, song, allLines, selectedLines, initialEdit: ImageEdit? = null)`; `ImageEditCardSpec.recapPage`, `.recapCovers`; `ImageEditorUiState.recapCovers`.
- Any later video/GIF share-edits implementation should consume `recapPageEdit`/`ImageEdit.recapPage` rather than re-render the story itself; the story Share action already hands the page model to the editor.

## Verification

- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1` → BUILD SUCCESSFUL.
- Project ktlint check on the changed Kotlin files → clean.
- No new dependencies, Room stays v11, English strings only in `values/strings.xml`, no version/test/history/README/metadata/contributor changes.
