# DOCS_DELTA — dl-tags-lyrics (run 12)

Implements `Id3DownloadTagWriter : DownloadTagWriter` and
`OnlineDownloadLyricsResolver : DownloadLyricsResolver` in src/main against
the revision-2 contract (`MusicCatalog`, Deezer + song.link, no credentials).
No shared-interface signature changed; no Room, strings, preferences or
version change. Koin bindings added in `MainModule.dataModule` (12 lines).

## Decisions

- **SYLT is written by hand (whole ID3v2.3 header).** Checked both libraries:
  the kyant TagLib wrapper (1.0.6) exposes only `getMetadata` property maps
  and `savePictures`/`savePropertyMap` — no raw `USLT`/`SYLT` frame API; and
  Jaudiotagger 2.3.15 `FrameBodySYLT` takes an opaque `byte[]` lyrics payload
  (its `SynchronisedLyrics` datatype), not structured per-line entries. To
  guarantee guide §3/§4.6 byte-exact frames, `Id3v23TagCodec` writes the
  ID3v2.3 tag directly (plain uint32 frame sizes, synchsafe header size) and
  parses it back for verification. This is the brief's "write that frame by
  hand" branch.
- **Revision-2 nullable WOAS preserved:** `WOAS` is written only when
  `DownloadTrackMetadata.spotifyUrl` is non-null/non-blank (Deezer/YouTube
  downloads have no `WOAS`); `verify` fails if a `WOAS` frame exists while
  `spotifyUrl` is null.
- **Text encoding:** text frames are UTF-16 with BOM (encoding 1, the
  v2.3-legal form guide §3 allows when UTF-8 is not permitted in v2.3);
  `USLT`/`SYLT` are UTF-8 (encoding 3), language `XXX`, as the brief requires.
- **TCON semantics:** for Synced/Instrumental the frame is written with empty
  text (its `tconValue` is `""`); for Unsynced/None
  `"No sincronizado"`, ToFix `"Letra a corregir"` verbatim. For a null status
  or `LyricsStatus.Error` no `TCON` frame is written (per the contract KDoc,
  Error carries no marker).
- **COMM fallback:** the `ytUrl` argument wins; when null/blank,
  `metadata.youtubeMusicUrl` (song.link) is used; when both are absent the
  frame is omitted. `COMM` is encoding UTF-8, lang `eng`, description `""`.
- **Cover:** `coverJpeg` is used when it is JPEG bytes; otherwise the cover
  is fetched from `metadata.coverUrl` (15 s timeouts, JPEG magic required,
  failure silently omits the `APIC` frame). `APIC` is type 3, `image/jpeg`,
  empty description. Bytes are embedded as supplied (no resize; the pipeline
  supplies the 640px cover).
- **Existing tags are replaced, audio preserved:** any ID3v2 (v2.3/v2.4)
  header/footer and a trailing ID3v1 block are stripped; the audio bytes are
  copied untouched through a temporary sibling file.
- **Lyrics order:** LRCLIB `/api/get` (artist/track/album/duration) → LRCLIB
  `/api/search` (closest duration, only candidates within ±2 s accepted) →
  NetEase (search `api/cloudsearch/pc`, lyrics `api/song/lyric/v1`). The
  first plain-only result is kept as fallback while later providers may
  upgrade it to synced; LRCLIB `instrumental: true` → `.lrc` exactly
  `"[au: instrumental]"`. No synced/plain anywhere → `None`; every provider
  unreachable → `Error`.
- **Deezer lyrics skipped (documented):** the public Deezer API exposes no
  lyrics endpoint usable without a user login, so the resolver does not call
  it. Revisit only if an unauthenticated endpoint appears.
- **NetEase quirks handled:** `api/search/get/web` returns 400 for plain
  GET/POST, so `api/cloudsearch/pc` is used (verified live); the
  `"暂无歌词"` (no lyrics yet) placeholder is filtered out, the `"纯音乐"`
  (pure music) marker maps to Instrumental, and YRC JSON lyric lines
  (`{"t":ms,"c":[{"tx":…}]}`) returned in the `lrc` field are converted to
  `[mm:ss.xx]` LRC lines.
- **`embed` also repairs the `.lrc` file:** when the file's content differs
  from the `lrcText` argument (or the file is missing) it is (re)written
  UTF-8 from `lrcText`, guaranteeing `.lrc == USLT == SYLT` afterwards.
  Previous `USLT`/`SYLT` frames are deleted, all other frames preserved
  raw, and the result is verified by re-reading the file.

## Verification

- Compile gate (`.orchestra/build-gate.ps1`, exit 0) on the final source for
  all three flavors: `:app:compileGithubDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin`, `:app:compileFdroidDebugKotlin`.
- Fixture round-trip harness (out-of-tree JVM program against the compiled
  github classes, no test source set added per rule 10; independent ID3
  parser, not the codec under test) — **ALL PASS**:
  version 2.3; `TIT2/TPE1` (joined `El Jose/El Pau`) `/TPE2/TALB/TRCK 12/14/
  TPOS 1/1/TDRC 2016/WOAS/TENC/TSSE Lavf58.76.100/TCON "Letra a corregir"`
  exact; `COMM` eng/empty-desc with the chosen YouTube Music URL; `APIC`
  `image/jpeg` type 3 with exact bytes; `verify` true; `WOAS` absent when
  `spotifyUrl` is null; `TCON` empty for Synced, absent for Error,
  `"No sincronizado"` for None; synced embed: `.lrc == USLT` and `SYLT`
  entries equal every `.lrc` line with tag times (`[00:21.38]` → 21380 ms,
  untagged lines → 0), other frames preserved; re-embed replaces previous
  USLT/SYLT (instrumental `"[au: instrumental]"` single frames); empty-lyrics
  embed succeeds. Jaudiotagger cross-read of the written file returns the
  correct title/artist and genre `Letra a corregir`.
- The harness caught (and the fixes were re-verified for) a missing BOM byte
  in UTF-16 text frames and a SYLT parser offset bug (timestamp-format and
  content-type bytes precede the description).

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — add entries under `data/download/`

- `data/download/Id3v23TagCodec.kt` — Hand-written ID3v2.3 codec for run-12
  downloads: strip/replace tags preserving audio bytes (temp-file swap),
  v2.3 frame encode/parse (also reads v2.4), UTF-16 text bodies, `COMM`,
  `APIC`, UTF-8 `USLT`/`SYLT` (`XXX`) builders/parsers and LRC line
  timestamps. Purpose: byte-exact guide §3/§4.6 frames where the TagLib
  wrapper has no raw-frame API and Jaudiotagger's SYLT payload is opaque.
  Dependencies: none (java.io/nio only). Consumed by: `Id3DownloadTagWriter`,
  `OnlineDownloadLyricsResolver`.
- `data/download/Id3DownloadTagWriter.kt` — `DownloadTagWriter` writing the
  guide §3 ID3v2.3 frames (TIT2, TPE1 joined "/", TPE2, TALB, TRCK, TPOS,
  TDRC, APIC type 3 image/jpeg, WOAS only when spotifyUrl non-null, COMM
  eng/"" with the YouTube Music URL, TENC label, TSSE Lavf58.76.100, TCON as
  lyrics-status marker) and verifying by re-reading. Cover comes from the
  `coverJpeg` argument or is fetched from `coverUrl`. Dependencies:
  `Id3v23TagCodec`, Ktor `HttpClient`. Bound in `MainModule.dataModule`.
- `data/download/OnlineDownloadLyricsResolver.kt` — `DownloadLyricsResolver`:
  LRCLIB get → search (±2 s) → NetEase (cloudsearch + lyric/v1, placeholders
  filtered, YRC JSON converted); Deezer lyrics skipped (login-only). `embed`
  deletes previous USLT/SYLT, writes/repairs the `.lrc` file, embeds
  USLT == SYLT == `.lrc` in ID3v2.3 and verifies by reading back.
  Dependencies: `Id3v23TagCodec`, `LRCLibResponse`, Ktor `HttpClient`. Bound
  in `MainModule.dataModule`.

### `AGENTS.md` — Repository Code Map, `data/download/` entry

- Extend the downloads-pipeline mention with: "the ID3v2.3 tag writer and
  lyrics resolver live in src/main (`Id3v23TagCodec` hand-writes the v2.3
  header incl. SYLT; `OnlineDownloadLyricsResolver` = LRCLIB get/search,
  then NetEase; Deezer lyrics skipped as login-only)".

### `docs/FEATURES.md` — downloads section

- Add: "Downloaded MP3s carry the exact ID3v2.3 tag set with `TCON` as the
  lyrics-status marker (`No sincronizado` / `Letra a corregir`; empty when
  synced or instrumental) and the `.lrc` file embedded byte-identically as
  `USLT` and per-line `SYLT`, verified by reading the tags back. Synced
  lyrics come from LRCLIB, then NetEase; instrumental tracks get
  `[au: instrumental]`."

### `docs/MISSING_FEATURES.md`

- No change from this worker (Whisper/LLM syncing remains run 11).

### ADR (docs-sync assigns the number; part of the run-12 downloads ADR)

- "ID3v2.3 tags for downloads are written by a small hand-written codec
  (`Id3v23TagCodec`) instead of TagLib/Jaudiotagger: the kyant TagLib
  wrapper exposes no raw SYLT/USLT frames and Jaudiotagger's SYLT payload is
  an opaque datatype byte array, neither of which can guarantee the guide's
  byte-exact §3 frames and §4.6 USLT/SYLT equality. Text frames use UTF-16
  (v2.3-legal), USLT/SYLT UTF-8 with language XXX; WOAS is omitted when the
  revision-2 metadata has no Spotify URL. Lyrics resolve LRCLIB → NetEase;
  Deezer lyrics are not used because they require a user login."
