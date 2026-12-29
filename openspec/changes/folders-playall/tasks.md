# folders-playall tasks

- [x] Folders: fixed current-folder title (root folder name when a single root is open) and fixed
      breadcrumb in the Aurora header.
- [x] Folders: play-all row fades and blurs progressively while scrolling (fade only < API 31).
- [x] Extract the Now Playing shuffle dialog content and special-mode rows into shared composables.
- [x] `PlayAllMode` stores a special shuffle mode; old preference values still parse.
- [x] Play-all mode circle opens the shared shuffle dialog + special-mode sheet on every header.
- [x] Play applies the special order to that source's songs with shuffle off.
- [x] Mode circle icon/description follow the chosen direct or special mode.
- [x] Strings, DOCS_DELTA and self-review.
