# Tasks

- [x] Translation document model, JSON codec and `files/lyrics_translations` store.
- [x] Flavor-isolated translation engine (`src/mlkit`, `src/nomlkit`) + Koin wiring.
- [x] Lyrics overflow: `Translation…` editor and `Show translation` toggle.
- [x] Editor: per-line fields, paste-a-block, language selection, clear, save.
- [x] Render translations under lines (smaller/dimmer), karaoke stays on the original.
- [x] Automatic translation for github/playstore: language identification, Wi-Fi-only default,
  explicit model-download confirmation with approximate size, cache in the same store.
- [x] Backup extra `Lyrics translations` (default ON) + restore content.
- [x] Compile gate for github, fdroid and playstore; fdroid dependency tree has no ML Kit.
