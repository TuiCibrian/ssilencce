# ADR-077: Local User Profile

## Status

Accepted (run 7b). Related decisions: ADR-040 (playback event history), ADR-043/ADR-048
(scheduled and selective backup), ADR-074 (inline lyrics), ADR-076 (unified named queues).
Run 12 fw12e clarification (no new decision, no schema change): profile artist attribution,
discoveries, achievements, recaps and the share card resolve each played song's artists from
the current library song by id through `TagSplitResolver` (`ProfileArtistResolver`); stored
artist strings are used only for songs no longer in the library, split with the configured
separators plus the legacy joiners `/` and `\` (never added as global separators). Artist
tiles/rows use the Artists-list Coil image pipeline and refresh after custom artist image
changes.

## Context

F2 asks for an optional local identity (user choice 3A) that gives the listener a place for a
name, bio, avatar, pinned lyric line and personal listening summary. The app already records
aggregate play counts, play events and history but has no identity surface. The profile must
stay local (no account or network), must not bloat the database with image bytes, and must
survive backups.

## Decision

- Add Room v11 with one `user_profile` table. The row is optional and fixed to id 1;
  `MIGRATION_10_11` creates it without touching existing data. This is the only Room schema
  change in run 7b; queue unification and scheduled repeats remain schema-neutral.
- Persist username, bio, the pinned lyric line and its source title/artist, plus an avatar
  revision timestamp. The avatar image is a center-cropped, EXIF-oriented, 512 px JPEG stored
  atomically at `files/profile/avatar.jpg` and compressed under 300 KiB. Picked images are
  opened once to read `BitmapFactory` bounds and reopened for the sampled decode. The
  bounds-only pass (`inJustDecodeBounds = true`) is expected to return no bitmap; that result
  is ignored, the opened stream and positive bounds are validated, and a null stream/bounds/
  decode, cap overflow or store failure returns false without replacing the previous avatar.
  Identity and photo save results are reported separately. No image bytes or absolute path are
  stored in Room; the UI derives the path from the internal file.
- Creation is an optional setup-wizard step with Skip; finishing the wizard persists the
  fields. The Home-header avatar opens the PF1 Compose profile screen, whose edit sheet uses
  the system Photo Picker (no storage permission) and accepts username/bio changes. Without a
  photo the avatar is the username monogram or a person fallback.
- Statistics are derived from existing data: approximate listening time from aggregate
  duration × play_count, current streak from recorded play-event days (with a one-day grace),
  library size from the visible library, and all-time favorites plus period-scoped top
  song/artist/album/genre lists. Aggregation runs on IO and is cached per period; there is no
  polling or hidden work.
- "Set as favorite line" is added to the shared lyrics selection bar; the pinned line is shown
  on the profile and can be cleared there.
- Backup writes `profile/user_profile.json` and `profile/avatar.jpg`; restore handles each
  entry independently, validates the image bounds/size (≤2 MiB, ≤512 px) and tolerates absent
  profile entries.

## Consequences

- Existing databases upgrade with one table creation; no existing table is rewritten.
- The profile is local-only and omitted when the user skips every identity field.
- An unusable picked image keeps the previous avatar and reports a photo-specific failure; a
  successful name/bio save is not reported as a total profile failure.
- Avatar changes invalidate Coil memory/disk keys through the revision timestamp.
- Top lists reuse the existing 100-row statistics window, so very large libraries use the
  same ranking semantics as Top Tracks/Top Artists; top lists show five rows.
- Profile backups add two archive entries and one restore category; older archives restore
  exactly as before.
- The profile screen defaults to All time; the selector exposes week, month, year and all
  time (the enum's Last 12 months value is intentionally not exposed by the profile).
- "Time listened" is an approximation: the sum of each recorded song duration × its play
  count; partial plays count as full duration because no listened-duration table exists.
- The current-day streak counts today when played, otherwise starts at yesterday; a missed
  full day breaks the streak. Streak data begins with the existing play-event table (v7).
- A profile row is created only when something is saved (identity, avatar or favorite lyric);
  an avatar-only/lyric-only row shows the default name/bio until edited.
- Top-list rows are display-only in this version (no new queue/player actions).

## Related

- `openspec/changes/profile/`, `openspec/changes/fixer-profile-tint/`,
  `openspec/changes/profile-artists-fw12e/`, `openspec/changes/image-crop-fw12e/`,
  `openspec/changes/fixer-crop-entry-fw12e/`, `openspec/changes/feedback-placement-fw12e/`.
- `docs/FEATURES.md` section 10, `docs/CODE_MAP.md` profile entries.
