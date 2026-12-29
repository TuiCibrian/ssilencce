# Tasks — fixer-profile-avatar

## Implementation

- [x] Fix the always-null bounds Elvis: validate the explicit source stream and positive bounds,
  ignore the expected `inJustDecodeBounds` null, and reopen the URI for the sampled decode.
- [x] Add `UserProfileStore` branch logging for avatar source, reopen, bounds, decode, compression
  and store outcomes; log the stored byte count on success.
- [x] Split `ProfileViewModel.saveProfile()` identity/photo results; log exceptions; choose
  identity-only, photo-only or both-failed message.
- [x] Add English `profile_photo_save_failed` / `profile_identity_save_failed` strings; keep the
  generic both-failed message.
- [x] Compile green in Debug and signed Release x86_64 (wrapper builds); release R8/lintVital pass.
- [x] Write DOCS_DELTA (docs agent applies; final docs not edited).

## Runtime evidence (silent ssilencce-mcp AVD)

These runs were recorded on the integrated bounds path. They are historical worker evidence, not a
baseline/fixed A/B; fresh QA still owns P1A/B.

- [x] Home -> Profile -> Edit -> Photo picker -> Save on Debug and signed Release.
- [x] Signed Release: JPEG, PNG, WEBP, HEIC/HEIF, large 15 MP JPEG save.
- [x] Debug: JPEG, PNG, WEBP, HEIC/HEIF save.
- [x] Release corrupt/undecodable PNG: `-1x-1` branch log + photo-specific toast.
- [ ] Debug large 15 MP JPEG.
- [ ] Debug corrupt/undecodable PNG + photo-specific toast.
- [ ] Setup-wizard optional profile photo step (both builds).
- [ ] ACTION_OPEN_DOCUMENT/document-provider fallback (unreachable on this AOSP API-36 image).
- [ ] Post-process-relaunch visual avatar assertion.
- [ ] Original POCO C75 valid-photo baseline: static bounds-Elvis cause identified; physical POCO
  execution not observed; fresh baseline FAIL vs integrated PASS remains pending.

## Handoff/cleanup

- [x] Preserve Release package data through the required signature change; archive and exact
  restore commands recorded.
- [x] Drop temporary SQLite triggers; verify no triggers/qa_* objects, `integrity_check=ok`.
- [x] Remove our profile avatars/rows and MediaStore fixtures; apps force-stopped; music 0/muted;
  adbd non-root; AVD released.
- [x] Write `.orchestra/AVATAR_HANDOFF.md` and `.orchestra/AVATAR_RUNTIME/RESULTS.md`.
