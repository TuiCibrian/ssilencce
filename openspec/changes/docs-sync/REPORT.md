# Run 2 docs-sync report

## Scope

Applied every run-2 `DOCS_DELTA.md` against the integrated tree and reconciled overlapping
bullets into one final description: notification-classic + qa-close-notification, album-merge,
multi-value-tags, library-views, scan-plus, tags-website-seek, headset-plus, system-guides,
auto-art-provider and cast-decode-on-device. No older BASE change was reapplied. No production
source, build file, version, metadata, README, contributor data, non-English strings or Room
schema was changed. No Gradle/assemble/lint command was run; the subdirector owns the final gate.

## Documents changed

- `docs/FEATURES.md` — Classic/default notification with the bound-service limit and retest
  status; Cast decode-on-device with EQ/tempo limits and receiver-verification caveat; album
  merge; multi-value tags; artist album grouping; genre album-artist/composer subcategories;
  song-row extra info; setup wizard/SAF/rescan/scan options; precise speed entry; seek cancel;
  website-info filter; headset Next/Previous override and output-device filter; balance warning;
  battery/background and system-access guides; navigation customization; ringtone access;
  opaque Auto artwork/cover-provider boundary; expanded Android Auto entry.
- `docs/MISSING_FEATURES.md` — removed/reworded every implemented run-2 gap (library browsing,
  scanning, tags, Now Playing seek, notifications, Cast decode-on-device, headset/Bluetooth,
  interface, OEM/battery, playback speed, Android Auto); retained the genuine remaining gaps
  (platform-dependent Small/Big notification styles, pending Classic Close runtime verification,
  APE/WMA, Cast receiver verification, companion cast app).
- `docs/CODE_MAP.md` — appended full per-file entries for all new source/resource files and
  update notes for every modified file; replaced the stale `CoverProvider` entry and removed
  stale `66CC` wording.
- `AGENTS.md` — condensed Repository Code Map updated for the new models, repositories, cast,
  notification, renderer, scanner, SAF, preferences, settings, library, sound and resource files;
  ADR range updated to ADR-069.
- `docs/agents/domain.md` — final count is 69 ADRs (ADR-001 through ADR-069), with summaries for
  the four new decisions.
- `docs/architecture/ADR-053-flavor-scoped-chromecast.md` — partially superseded for the
  decode-on-device mode; DSP consequence corrected.
- `docs/architecture/ADR-065-custom-notification-styles.md` — partially superseded for the
  Classic default and Android 13+ replacement behavior.

## ADRs created

Draft numbers collided on ADR-066; resolved sequentially in this order:

- ADR-066 — App-rendered Classic notification on Android 13+
- ADR-067 — Configurable album identity with synthetic album ids
- ADR-068 — External artwork provider policy
- ADR-069 — Opt-in Cast decode-on-device PCM streaming

Final ADR count: **69**.

## Known limitations

- Classic activity-open Close is fixed in source (pause without fade, `persistStateNow`,
  foreground/started teardown, notification removal, Media3 repaint gate). The fixed-APK retest
  was **BLOCKED** by repeated host qemu access-violation crashes at playback start, so BUG-1 is
  open/pending runtime verification. The pre-fix APK evidence remains valid for the
  expanded/collapsed layout, favorite toggle, paused progress and swipe-away Close only. Android
  can keep a bound service object alive; only its paused state remains, and the next play
  restores the notification.
- Cast decode-on-device captures balance/mono/ReplayGain PCM only. EQ (output `AudioEffect`) and
  tempo (Sonic, after the tap) are not streamed, float output falls back to source-file casting,
  and no Cast receiver was available. Receiver playback, seek/reconnect and long-session memory
  remain unverified.
- Auto artwork tokens are opaque and process-local; the provider was registered and negative
  routes returned no result, but a positive artwork fetch was not exercised. This is a
  source-level boundary review, not a security or runtime PASS.
- Broad run-2 UI smoke coverage is partial because the API 36 emulator host crashed repeatedly;
  album merge, multi-value tags, library views, scanning, website/tempo, headset hardware,
  system guides and Android Auto remain code/partial-settings evidence unless stated otherwise.
- No physical-device, release-keystore, Bluetooth/AVRCP, Android Auto host or Cast receiver PASS
  is claimed.

## Cleanup

Deleted all 14 `STATUS` files under `openspec/changes/` after verifying each target resolved inside
`_integration/openspec/changes`. No replacement STATUS file was created.

DONE docs-sync
