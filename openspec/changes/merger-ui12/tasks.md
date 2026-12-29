# Tasks

- [x] Apply `dl-ui.patch` (30 paths) with `git apply --3way`.
- [x] Resolve `app/build.gradle.kts`: github = single github manifest
      (cast meta-data + alias + pipeline receiver/permission — last
      `manifest.srcFile` wins, verified in merged output); fdroid =
      downloads manifest; playstore = cast only.
- [x] Resolve `app/src/downloads/AndroidManifest.xml`: dataSync permission
      + action receiver PLUS Spotify/Deezer share alias.
- [x] Resolve `util/Preferences.kt`: single `downloadsWifiOnly` /
      `downloadsPaused` (pipeline semantics) plus UI notice keys/accessor,
      no duplicates.
- [x] Preserve checkpoint: Room v12 + `MIGRATION_11_12`, real
      `WorkDownloadManager`/LAME/NewPipe bindings, source sets, minSdk 26,
      moduleignore fixes. No placeholders replace real implementations.
- [x] Compile gate (shared 2-slot): github + fdroid + playstore Kotlin compile.
- [x] ktlint format/check on touched files.
- [x] Focused own-delta review vs `.orchestra/PATCH_BASE` (UI paths only).
