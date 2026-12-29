# merger-ui12 — merge final dl-ui into seeded checkpoint

## Why

Run 12 seeded checkpoint (compile-green: LAME + metadata + tags/lyrics +
YouTube matcher + pipeline merged, real `WorkDownloadManager` bound, Room
v12) lacks the downloads UI. The final UI patch (`dl-ui.patch`) must land on
top of it without losing either side's work.

## What Changes

- Apply `dl-ui.patch` (30 paths) with `git apply --3way` onto this worktree.
- Resolve the three predicted conflicts keeping BOTH sides:
  - `app/build.gradle.kts`: github merges the single
    `src/github/AndroidManifest.xml` (AGP merges one manifest per flavor —
    the last `manifest.srcFile` call wins, verified empirically; that file
    now carries cast meta-data + share alias + pipeline receiver/permission);
    fdroid merges the downloads manifest; playstore unchanged (cast only,
    no UI entry). Every existing source set/dependency is kept.
  - `app/src/downloads/AndroidManifest.xml`: pipeline
    `FOREGROUND_SERVICE_DATA_SYNC` permission + `DownloadActionReceiver`
    PLUS the UI `DownloadsActivity` share/View alias (open.spotify.com,
    deezer.com, www.deezer.com, deezer.page.link).
  - `util/Preferences.kt`: ONE `downloadsWifiOnly` (pipeline semantics,
    default true) and ONE `downloadsPaused` (default false), PLUS the UI
    `downloadsNoticeShown` accessor and the `DOWNLOADS_NOTICE_SHOWN` /
    `DOWNLOADS_RESET_NOTICE` keys. No duplicated keys/accessors.
- Everything else from the patch applies unchanged: Downloads Compose
  screens/ViewModel, navigation + settings entries gated on
  `DownloadsFeature`, share-intent handling in `MainActivity`, strings
  (values only), nav graphs, preferences XML, original `dl-ui` OpenSpec
  metadata. Room v12/`MIGRATION_11_12`, LAME/matcher/manager bindings,
  minSdk 26 and moduleignore fixes are preserved.
- No UI redesign or behavior changes beyond the merge.
