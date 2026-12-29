# Tasks — profile-artists-fw12e

- [x] Add `ProfileArtistResolver` (current-song `TagSplitResolver` credits, legacy fallback split,
      artist model building, first-play expansion, artist aggregate).
- [x] Add DAO queries for per-song artist play counts (all-time and period) and per-song artist
      first plays.
- [x] Resolve profile insights (discoveries, achievements, first-play dates, recap new artists)
      through current songs and the resolver.
- [x] Rebind profile song/album/artist/favorite/recap/share-card statistics to current songs and
      split artists; split legacy stored strings only for missing songs.
- [x] Use the artist image pipeline for profile favorite artist, top artist rows, discoveries,
      recap top-artist/discovery rows, share card top artist/top-three rail, and the Recap image
      editor template; refresh live on custom image changes.
- [x] Format touched Kotlin files, compile all three flavors through the shared build gate, run
      `gradlew --stop`, self-review, complete DOCS_DELTA and STATUS.
