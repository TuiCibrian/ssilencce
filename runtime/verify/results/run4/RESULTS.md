# Run 4 emulator smoke — observations

Date: 2026-11-27. AVD `ssilencce-mcp` (Android 16 / API 36, x86_64, 540x1200 @ 210 dpi).
Emulator started with DEFAULT GPU (window visible; no swiftshader/angle/`-no-window`).
APK installed in place: `ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`,
SHA-256 `284865AE9568800FB6430B9CC25203D3A3DCC6F4AC34D18DAFE3309EA53A6514`.
No build/lint was run; app code untouched.

## Natural (alphanumeric) sorting — Title PASS; Album retest PASS (earlier discrepancy was test setup)

Fixture: 5 MP3s under `/sdcard/Music/QA/QAOrder` (QA Order Artist, genre
QA Order Genre). Titles `QA Sort 2` (track 1), `QA Sort 10` (track 2),
`QA Sort 1` (track 3), `QA Sort Extra`; albums `QA Order Album`,
`QA Order Album 10`, `QA Order Album 2` (the latter differ only by the numeric token).

- Fresh setting: Library > **Natural (alphanumeric) sorting** summary
  “All fields use natural ordering (‘Track 2’ before ‘Track 10’)”. The dialog had
  all 8 rows `checkable=true checked=true`.
- Cleared **Title**, applied: summary became
  “Natural ordering: Album, Artist, Album Artist, Composer, Genre, File name, Folder / path”;
  the persisted set contained the same 7 tokens. Songs list (quick search `QA Sort`,
  sort key Name ascending) order was
  `QA Sort 1, QA Sort 10, QA Sort 2, QA Sort Extra` (plain lexical).
- Re-enabled **Title** and disabled **Album**: Songs order returned to
  `QA Sort 1, QA Sort 2, QA Sort 10, QA Sort Extra` (natural). Albums list, quick
  search `QA Order Album`, order was `QA Order Album, QA Order Album 10,
  QA Order Album 2` (as expected while Album was disabled).
- **Follow-up raw state before the retest (exact):** `album_sort_order=az_key`,
  `album_descending=true`, locale `en-US`
  (`persist.sys.locale`, `system_locales`, `ro.product.locale`).
  `sorting_natural_fields` contained 7 tokens — `path, artist, album_artist,
  composer, file_name, genre, title` — with **`album` absent**. The Albums sort
  submenu had Name `checked=true` and Descending `checked=true`; the natural-sort
  dialog had the Album row `checked=false`.
- **Correction:** the earlier attempt to re-enable Album did not persist; the
  stored set still lacked `album`. The earlier “Album toggle ineffective”
  observation was therefore a test-setup artifact, not a product defect, and is
  retracted.
- Retest steps: explicitly tapped the **Album** row in the natural-sort dialog
  (`checked=false` → `checked=true`; uiautomator then showed all 8 rows checked,
  summary “All fields use natural ordering…”), then explicitly tapped **Name** in
  the Albums sort submenu (rather than relying on the checked state).
  - With Descending still checked, row-major grid order (bounds y then x) was
    `QA Order Album 10` `[20,418][178,442]`, `QA Order Album 2`
    `[286,418][433,442]`, `QA Order Album` `[20,758][152,782]` =
    `10, 2, base` (natural descending).
  - Explicitly cleared Descending (`album_sort_order=az_key`,
    `album_descending=false`); after re-entering the filter the row-major order
    was `QA Order Album` `[20,418][152,442]`, `QA Order Album 2`
    `[286,418][433,442]`, `QA Order Album 10` `[20,758][178,782]` =
    `base, 2, 10` (natural ascending).
  No Album natural-sorting defect remains after correct setup.

## Advance Shuffle within-group order

Settings > Playback > Shuffle mode exposed all six selectors. Defaults matched the
persisted values before changes: album `track_key:asc`, artist/album-artist/composer
`az_key:asc`, genre/folder `path_key:asc`. Changing one selector did not change the
other five.

Runtime queues (opened through the in-app Queue browser after each shuffle):

| Entity | Configured order | Queue order observed (first group / whole filtered group) |
| --- | --- | --- |
| Album | Title (A-Z) | `QA Sort 1, QA Sort 2, QA Sort 10` (QA Order Album group, contiguous), then `QA Other`, then `QA Sort Extra` |
| Artist | Title (Z-A), mode ByGroup | `QA Sort Extra, QA Sort 10, QA Sort 2, QA Sort 1, QA Other` |
| Album artist | default Title (A-Z), mode ByGroup | `QA Other, QA Sort 1, QA Sort 2, QA Sort 10, QA Sort Extra` |
| Genre | Title (Z-A) | `QA Sort Extra, QA Sort 10, QA Sort 2, QA Sort 1, QA Other` |
| Folder | Title (Z-A) | `QA Sort Extra, QA Sort 10, QA Sort 2, QA Sort 1, QA Other` (one contiguous folder group in a 29-song queue) |
| Composer | default Title (A-Z) | search `Alice`: `Alpha One, Alpha Two, Gamma One, Gamma Two` |

- Album grouping stayed contiguous while groups were randomized; genre/folder
  shuffle buttons are now enabled and produced grouped queues.
- Composer was exercised through the Composers list with its default Title (A-Z)
  order; the queue follows the expected alphabetical order.

## Classic notification — PASS

- Initial persisted defaults before changes: `notification_style=classic`,
  `notification_background=theme`, `notification_classic_up_next=false`.
- Set Background to **Custom color** and picked preset `#0D47A1`; enabled
  **Up next list**. Persisted: `notification_background=custom`,
  `notification_background_color=-15906911` (0xFF0D47A1), up next `true`.
- Rebuilt the notification through its Play/Pause action, then expanded the Classic
  row. UI tree showed the preserved rows: title `Beta Two`, subtitle `Beta Artist`,
  favorite, progress `0:01 / 0:20`, Close, Previous, Play/Pause, Next, plus:
  - `Up next`
  - `Beta One - Beta Artist`
  - `Alpha Two - Alpha Artist`
  - `Alpha One - Alpha Artist`
- The three preview rows matched real navigation exactly: three MEDIA_NEXT events
  produced `Beta One`, `Alpha Two`, `Alpha One`.
- Screenshot: `classic-notification-upnext-custom.png` (540x1200, SHA-256
  `6D5754F12161F7577A278F9FA7AA92F055F71B69AD1A6495156E31EC45129DE5`). Pixel
  samples inside the notification background are exactly `#0D47A1`, confirming the
  custom background; the expanded layout and the three Up next rows are visible in
  the UI tree used for the capture.
- Default-off/theme behavior was then restored and checked: Up next off
  (`notification_classic_up_next=false`) and Background Theme
  (`notification_background=theme`). After a notification rebuild and expansion the
  Classic row still showed title/subtitle, favorite, progress (`0:19 / 0:20`),
  Close, Previous, Play/Pause and Next, and had **no** `notification_classic_up_next_*`
  nodes. The default Classic layout therefore remains unchanged. (The one saved
  screenshot is the required custom-background + Up-next capture.)

## Notes

- No app crash, ANR or FATAL exception was observed during these checks; the last
  3000 logcat lines contained no `FATAL EXCEPTION`/`ANR in com.ssilencce`.
- No rebuild/reinstall is needed for these observations; the installed APK is the
  supplied green-gate GithubDebug build (version 1.4.0-beta.3.debug, code 1400103).
- Fixtures and transient helper dumps are kept outside the evidence tree.
