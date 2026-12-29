# Tasks — fixer-artist-callback-fw12d

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md` and `AGENTS.md`.
- [x] Audit every `IArtistCallback`/`ISearchCallback` artist menu route and `ArtistImageMenu` preparation.
- [x] Wire `ArtistDetailFragment` similar-artist rows and `DetailListFragment` artist grid to
      `Artist.onArtistMenu(this, menuItem)` using the clicked artist and attached/STARTED host guard.
- [x] Confirm Home, Search, Genre detail and Artist list callbacks already delegate; no identical
      dead route remains.
- [x] Format touched Kotlin files with `scripts/ktlint.ps1`.
- [x] Run the shared three-flavor compile gate (github/fdroid/playstore Kotlin).
- [x] Focused self-review of the diff vs `.orchestra/PATCH_BASE`.
- [x] Write proposal, tasks and `DOCS_DELTA.md`; no maintained docs edited.
