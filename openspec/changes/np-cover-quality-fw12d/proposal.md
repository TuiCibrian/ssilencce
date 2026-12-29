# Now Playing cover quality (run 12 fix wave 4)

## Why

On the POCO C75 (720x1640, release APK) Now Playing artwork still looks softer than
the source APIC (embedded covers are commonly 1000-1400 px JPEGs). The previous fix
sized the Now Playing decode correctly, but the artwork surfaces still had four
quality/memory gaps:

- The default artwork policy (`ignore_media_store=false`) makes `AudioCoverFetcher`
  read MediaStore's `audio/albumart/<albumId>` thumbnail for every request, even
  full-screen Now Playing/lock-screen requests, instead of the full embedded APIC
  (or the configured folder cover). MediaStore may return a downscaled JPEG.
- Legacy `ImageView.songImage/albumImage/...` requests did not set a size, so Coil
  used `Size.ORIGINAL` (full APIC decode or cache reuse across differently sized
  views, including the lock-screen cover and mini player). The lock-screen cover
  also shared Coil's default `AudioCoverKeyer` cache key with the mini player and
  other views, so a smaller cached bitmap could be reused.
- The lock-screen wallpaper decoded the album cover at a huge full-screen size for
  a blurred background, and the Compose mini-player artwork used a shared default
  key/size resolution.
- `CoverProvider`'s 7-day JPEG cache was keyed by song id + size only, so a
  previously cached low-resolution file could survive the source fix.

## What Changes

- `AudioCoverFetcher` uses the full embedded APIC (TagLib front cover) or the
  folder cover when "Use folder images" is enabled for large requests
  (`>= 256 px` side, including `Size.ORIGINAL` and `1000-1400 px` full-screen
  requests), with MediaStore album art only as a fallback. Small list thumbnails
  keep the fast MediaStore path. Online Deezer fallback uses `ImageSize.LARGE`
  for those requests too.
- Shared crisp-cover request policy (`coil/CoverArtworkRequests.kt`): ARGB_8888,
  no hardware bitmaps, no RGB_565, no crossfade, size + artwork-identity memory
  cache keys. Now Playing pages use view-sized FILL/EXACT requests, lock-screen
  cover uses its measured pixel side, Compose mini-player uses an explicit sized
  request, and legacy ImageView helpers default to `ViewSizeResolver` so no cover
  request decodes at `Size.ORIGINAL`.
- Lock-screen wallpaper requests a bounded 256 px blurred-background bitmap.
- `CoverProvider` cache filenames gain a schema version (invalidating old cached
  low-res JPEGs and pruning obsolete files); its decode request is explicitly
  ARGB_8888 software; `CoilBitmapLoader` (notification/asynchronous artwork) uses
  an explicit 1024 px ARGB_8888 request.
- No Room schema change, no new preferences, no new strings, no version changes.
