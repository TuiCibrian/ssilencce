# DOCS_DELTA — fixer-avatar-finalize

Final docs are not edited by this worker. This follow-up only changes
`UserProfileStore.kt` plus this delta/status.

## Root cause — bounds-only decode returns null

`BitmapFactory.decodeStream(input, null, options)` with `options.inJustDecodeBounds = true`
returns `null` by contract: bounds-only mode fills the `Options` fields and intentionally allocates
no `Bitmap`. The original avatar path piped that documented null through a `use { ... } ?: return
null` Elvis check, so every valid image was rejected before the bounds values were consulted.

The integrated fix (preserved here) discards the bounds-pass return value and validates the opened
InputStream through `bounds.outWidth`/`bounds.outHeight` (both must be positive) before reopening
the URI for the sampled decode. Decode, EXIF rotation, crop, compression, storage and URI grant
behavior are unchanged.

## Follow-up — diagnostic MIME lookup is best effort

`ContentResolver.getType(uri)` supplies avatar log metadata only. It is now
`runCatching { ... }.getOrNull()` (the same convention as `CastMediaItemConverter` and
`ReplayGainTagWriter`), so a provider that throws on the type query cannot fail an otherwise valid
avatar save. A missing type is simply logged as `mime=null`.

## Documentation impact

- `docs/CODE_MAP.md`: no change; `UserProfileStore.kt` responsibilities are unchanged.
- `docs/FEATURES.md`: no user-facing change.
- `docs/MISSING_FEATURES.md`: no change.
- ADR: none; no architectural, schema or version decision.

## Verification

- Wrapper compile only: `.orchestra/build-gate.ps1` -> `:app:compileGithubDebugKotlin` green.
- One focused diff review; no other source files touched.
- Runtime baseline/candidate verification remains pending for recovery QA, which alone owns the
  AVD. No physical-phone result is claimed.

## Post-integration docs addendum

The `docs/CODE_MAP.md: no change` statement above is scoped to this MIME follow-up. The integrated
profile-avatar change also fixed the original bounds-only decode Elvis; docs-sync-fixers documents
that read/decode contract, the separate photo/identity results and the expected-null bounds pass in
`docs/CODE_MAP.md`, `docs/FEATURES.md` and ADR-077. This finalizer added no production file and no
new responsibility. Runtime P1A/B remains pending and QA-owned.
