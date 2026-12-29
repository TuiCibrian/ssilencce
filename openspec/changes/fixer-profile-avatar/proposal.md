# Proposal — fixer-profile-avatar (profile photo save diagnosis)

## Why

The user reported `R.string.profile_save_failed` when setting a profile photo from a release APK
on a POCO C75. The combined save path hides which part failed (photo vs name/bio/database), and the
original bounds-only decode treated the documented null from `BitmapFactory.decodeStream` with
`inJustDecodeBounds = true` as a failure, so valid images never reached the decoder.

## What changes

- Fix the bounds pass: open the source stream explicitly, ignore the expected bounds-only null,
  validate the opened stream and positive bounds, and reopen the URI for the sampled decode.
- Add branch-level `UserProfileStore` logging for the avatar source/reopen/decode/bounds/
  compression/store outcomes (no URI or image bytes), plus a stored-byte-count success log. The
  diagnostic MIME lookup is best effort.
- Split `ProfileViewModel.saveProfile()` identity and photo results, log their exceptions, and
  choose an identity-only, photo-only or both-failed message.
- Add English strings `profile_photo_save_failed` and `profile_identity_save_failed`; keep
  `profile_save_failed` for the both-failed case.
- No Room schema/version change, no queue/playback change, and no URI grant or provider selection
  change.

## Truth boundary

The original always-null bounds Elvis statically explains the valid-photo save failure. The original
worker did not reproduce that failure on its Debug or signed R8 Release runs and did not test a
physical POCO. Fresh QA must prove baseline valid-photo FAIL versus integrated fixed PASS without
uninstall/wipe/version/schema downgrade; no runtime A/B or physical-phone result is claimed here.
The intentionally corrupt 120-byte PNG (`-1x-1` bounds) is a separate expected failure branch, not
the phone's cause. Healthy-DB identity failure is source-verified only (not fault-injected).
