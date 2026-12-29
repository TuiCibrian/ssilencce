# DOCS_DELTA — fixer-profile-avatar

Final docs are not edited by this worker. Apply the bullets below in a docs pass if this change is
integrated.

## Post-integration source correction — bounds-only decode returns null by contract

The original `createAvatarBytes` used
`BitmapFactory.decodeStream(input, null, bounds)` with `bounds.inJustDecodeBounds = true` inside a
Kotlin `use { ... } ?: return null`. Android documents that the bounds-only pass returns null while
filling `outWidth`/`outHeight`, and `use` returns its block result, so that Elvis rejected every
valid image before the bounds values were read.

The integrated fix opens the source stream explicitly, ignores the expected bounds-pass null,
validates the opened stream and positive bounds, and reopens the URI for the sampled decode. This is
a functional fix for the valid-photo save failure, not only extra logging. The finalizer follow-up in
`fixer-avatar-finalize` makes the diagnostic MIME query best effort.

References: <https://developer.android.com/reference/android/graphics/BitmapFactory.Options#inJustDecodeBounds>
and <https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.io/use.html>.

## docs/CODE_MAP.md — updated entries

- `data/local/profile/UserProfileStore.kt` — add to Responsibilities/Notes: source/reopen, bounds,
  decode, compression and store branch diagnostics plus a stored-byte-count success log (no URI or
  image bytes logged); the bounds-only result is expected to be null and is ignored; the opened
  stream and positive bounds are validated before the sampled decode. `saveAvatar` now accepts valid
  images that the original always-null Elvis rejected.
- `ui/screen/profile/ProfileViewModel.kt` — add to Responsibilities/Notes: identity and photo are
  saved and reported separately; exceptions are logged; `saveProfile` selects identity-only,
  photo-only or both-failed toast text instead of one generic failure.
- `res/values/strings.xml` — document `profile_photo_save_failed`,
  `profile_identity_save_failed` and the reworded generic `profile_save_failed` (English only).

## docs/FEATURES.md

Append to the **Local profile** bullet (section 10):

```
Photo import opens the picked source for bounds, ignores the expected null from the
inJustDecodeBounds pass, validates the opened stream and positive bounds, and reopens the URI for
the sampled decode. A failed photo is reported separately from a name/bio failure and keeps the
previous avatar; an unusable image is a normal photo failure, not a profile-wide failure.
```

## docs/MISSING_FEATURES.md

No change.

## docs/agents/domain.md

No change (no new ADR or stack/layering decision).

## AGENTS.md

Append to the profile/setup file-map line: picked images are bounds-validated and reopened for the
sampled decode, and profile saves report photo and name/bio failures separately.

## ADR

Update ADR-077's avatar decision/consequences with the expected bounds-only null, the reopened
sampled decode and the separate photo/identity result. No new ADR, schema change or version change.

## Incident history (preserved)

- The user reported `profile_save_failed` when setting a photo from a release APK on a POCO C75.
- The original worker did not reproduce the valid-photo failure on its Debug or signed R8 Release
  runs and recorded only the silent/generic error-handling defect. Those observations are retained
  as incident history; they do not establish that the original baseline path works.
- The confirmed corrupt 120-byte PNG (`Avatar bounds are invalid (-1x-1)`) is an intentional
  diagnostic branch test, not the user's photo and not the cause of the valid-photo failure.
- Healthy-DB identity failure is source-verified only; fault injection was attempted then
  prohibited and removed, with no residue.
- ACTION_OPEN_DOCUMENT fallback could not be forced on the AOSP API-36 system photo picker and is
  left to fresh QA on an appropriate device/image.
- Physical POCO execution was not observed. Fresh QA must prove baseline valid-photo FAIL versus
  integrated fixed PASS without uninstall/wipe/version/schema downgrade. Runtime P1A/B remains
  pending; no runtime A/B or PASS is claimed here.
- Debug large 15 MP, Debug corrupt-image message, the setup-wizard photo step, the fallback and a
  post-relaunch visual assertion remain pending for parent fresh QA.

## Decisions

- The original valid-photo failure is now statically explained by the always-null bounds Elvis;
  the fix validates the actual source stream and reopens it for the sampled decode.
- The work also fixes the silent/generic error handling: photo and identity results are reported
  separately. This does not change the URI grant or provider selection path.
- The corrupt PNG remains a separate expected failure branch. It must not be called the phone's
  cause.
- Fresh baseline/fixed A/B and all remaining runtime cases are owned by QA after Gate 2.
