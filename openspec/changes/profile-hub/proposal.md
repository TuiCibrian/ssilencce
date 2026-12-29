# Proposal: Profile hub

## Why

Run 7b added the local profile (PF1 screen, edit sheet, `user_profile` v11, avatar file and
backup), but the profile was only reachable from the Home avatar and its layout was fixed.
Run 8 turns it into a hub: entry points in Settings and the Aurora drawer, one edit gesture,
and a customization surface for sections, header tint, listening-history pause and statistics
reset.

## What Changes

- Add a profile card at the top of the Settings root (64 dp avatar/monogram, name, one-line
  listening summary, View profile chevron). Without an identity the card says "Create your
  profile" and opens the profile edit sheet directly.
- Replace the Aurora drawer app-mark header with a 52 dp avatar, name and "View profile" row;
  tapping opens the profile. The header is outside the drawer edit groups and is not removable.
- Keep the Home header avatar behavior unchanged.
- Make the 56 dp glass pencil circle at the top-end of the profile screen the only edit entry
  (remove the toolbar edit icon, avatar click and edit hint). Move "Customize profile" into the
  profile toolbar overflow.
- Add the Compose **Customize profile** screen with:
  - a persisted section order/visibility list (Stats, Favorite lyric, Favorites and Top lists are
    implemented; Year in music, Achievements and When you listen are reserved ids hidden until
    later updates);
  - a default-off **Header color from your top song** switch using the cover palette clamped by
    `PlayerBackgroundColor`;
  - a default-off **Pause listening history** switch that gates play counts, play events,
    history and skip statistics while playback, scrobbling and resume positions keep working;
  - a confirmed **Clear statistics…** action deleting play counts, play events and history only.
- Persist all new state in SharedPreferences; no Room schema change, no new permissions, no
  polling and no background statistics work.
