# DOCS_DELTA — merger-ui12

Merge-only change: no new features or behaviors are introduced by this
worker. All UI documentation content is already carried verbatim in
`openspec/changes/dl-ui/DOCS_DELTA.md` (applied with the patch) and must be
applied by the docs agent exactly as written there, with the single
amendment in "Decisions" below (github manifest now also carries the
pipeline receiver/permission):

- `docs/CODE_MAP.md`: entries for `ui/screen/download/*`,
  `DownloadShareLinks`, the `Preferences` downloads keys and the
  github/fdroid manifest technique — as specified in
  `dl-ui/DOCS_DELTA.md`.
- `docs/FEATURES.md` / `docs/MISSING_FEATURES.md` / ADR (UI) bullets:
  as specified in `dl-ui/DOCS_DELTA.md`.

No additional doc edits are needed for this merger itself.

## Decisions

- **Manifest technique (root cause, empirically verified).** Keeping all
  three `manifest.srcFile` calls for github (cast + downloads + github)
  does NOT merge them: AGP merges one manifest file per flavor — the last
  `manifest.srcFile` call wins. Verified with
  `:app:processGithubDebugMainManifest`: the merged github manifest had
  cast meta-data + share alias but was missing the pipeline
  `DownloadActionReceiver` and the `FOREGROUND_SERVICE_DATA_SYNC`
  permission from `src/downloads/AndroidManifest.xml`. Resolution keeping
  BOTH sides' content: github merges only `src/github/AndroidManifest.xml`,
  which now carries cast meta-data PLUS the share alias PLUS the pipeline
  dataSync permission/receiver (identical declarations to the downloads
  manifest). fdroid merges `src/downloads/AndroidManifest.xml`
  (permission + receiver + alias). playstore keeps cast only. This amends
  the dl-ui delta's "github+fdroid manifests" bullet: the github manifest
  file additionally declares the receiver/permission. The dl-pipeline
  delta's "`manifest.srcFile(...)` for github+fdroid" note should be read
  accordingly (github's pipeline declarations live in its flavor manifest).
- **Preferences merge.** Both sides defined `downloadsWifiOnly` /
  `downloadsPaused`: kept ONE accessor each with the pipeline semantics
  (defaults true / false, unchanged). The UI's `downloadsNoticeShown`
  accessor and the `DOWNLOADS_NOTICE_SHOWN` / `DOWNLOADS_RESET_NOTICE` keys
  were added alongside. No duplicated keys or accessors.
- **Downloads manifest merge.** `src/downloads/AndroidManifest.xml` keeps
  the pipeline permission + `DownloadActionReceiver` and gains the UI
  `DownloadsActivity` alias (SEND text/plain; VIEW open.spotify.com,
  deezer.com, www.deezer.com, deezer.page.link).
- The inherited `ui/screen/download/DownloadPackage.kt` package marker
  (seeded checkpoint) is left untouched; it declares nothing.
- Room v12 + `MIGRATION_11_12`, the real `WorkDownloadManager` /
  `NewPipeYouTubeMusicMatcher` / `LameMp3Transcoder` bindings, minSdk 26
  and the moduleignore fixes are preserved unchanged (outside this delta).

## Verification

- Shared 2-slot gate, exit 0 each: `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`.
- `:app:processGithubDebugMainManifest` / `processFdroidDebugMainManifest`
  / `processPlaystoreDebugMainManifest` succeed; merged-manifest counts:
  github — alias 1, receiver 1, FGS permission 1, cast meta-data 1;
  fdroid — alias 1, receiver 1, FGS permission 1, cast meta-data 0;
  playstore — all downloads entries 0, cast meta-data 1 (no entry point).
- ktlint format/check on touched files: clean (one stray conflict-marker
  character introduced during resolution in `Preferences.kt` /
  `app/build.gradle.kts` was found by ktlint and removed; re-checked clean).
- Focused own-delta review vs `.orchestra/PATCH_BASE`: exactly the 30
  `dl-ui.patch` paths; no placeholders, no locale/version/metadata edits.
