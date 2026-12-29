# fixer-r8-12 DOCS_DELTA

## Root cause

Run-12 added NewPipeExtractor v0.27.1 (github/fdroid only), which pulls
`org.mozilla:rhino`/`rhino-engine` 1.8.1. Neither the NewPipe jar nor the Rhino jars
ship consumer ProGuard rules (verified in the Gradle cache), so
`minifyGithubReleaseWithR8` failed on desktop-JDK classes Rhino references
(`java.beans.*` from `JavaToJSONConverters`, `javax.script.*` from rhino-engine's
`META-INF/services/javax.script.ScriptEngineFactory`). After suppressing those, a
second iteration surfaced Rhino optimizer references to JDK-internal
`jdk.dynalink.*` (invokedynamic support, absent on Android) — added
`-dontwarn jdk.dynalink.**` per the rules R8 generated in `missing_rules.txt`.

## Change (only `app/proguard-rules.pro`, +21 lines after the Jaudiotagger block)

Documented NewPipeExtractor README rules (verified via ctx7
`/teamnewpipe/newpipeextractor`) plus the missing-class suppressions:

```
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn org.mozilla.javascript.tools.**
-dontwarn jdk.dynalink.**
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-keep class org.schabi.newpipe.extractor.timeago.patterns.** { *; }
```

## Already covered — deliberately unchanged

- **LAME JNI:** `lib-encoder-lame/consumer-rules.pro` (wired via
  `consumerProguardFiles`) already keeps `LameEncoder` + all native methods.
  Verified in the githubRelease `configuration.txt` (consumer rules merged),
  `seeds.txt` (class + `nativeInit/Encode/Flush/Close/GetVersion` seeded), and the
  APK itself (dex contains the unobfuscated native names; `libssilencce-lame.so`
  exports the matching `Java_com_ssilencce_encoder_lame_LameEncoder_*` symbols).
- **Download serialization models:** `com.ssilencce.core.model.download.*` is
  already kept by the pre-existing `-keep class com.ssilencce.core.model.** { *; }`.
  Verified in githubRelease `mapping.txt`: `DownloadJob`, `DownloadTrackMetadata`,
  `DownloadCollection`, `YtCandidate` (and their `$Companion`/`$$serializer`) map to
  their original names. Internal DTOs outside that package (e.g. SongLink DTOs in
  `data.download`) are obfuscated but present and reached via explicit
  `.serializer()` calls, so kotlinx descriptors (hardcoded serial names) still work.

## Verification

- `./gradlew :app:assembleGithubRelease -PallowDebugSigning=true` — BUILD SUCCESSFUL;
  no `missing_rules.txt` generated; `mapping.txt` keeps
  `org.mozilla.javascript.Context`, `org.mozilla.classfile.ClassFileWriter` and
  `org.schabi.newpipe.extractor.timeago.patterns.{en,de,es}` under their original names.
- `./gradlew :app:assembleFdroidRelease -PallowDebugSigning=true` — BUILD SUCCESSFUL;
  no `missing_rules.txt`; Rhino `Context` and `LameEncoder` kept.
- `./gradlew :app:assemblePlaystoreDebug` — BUILD SUCCESSFUL (rules are no-ops there).

## DOCS_DELTA bullets for the docs agent

- `docs/CODE_MAP.md` — no per-file entry exists for `app/proguard-rules.pro`; add to
  the root/build entry (next to the `app/build.gradle.kts` bullet):
  - `app/proguard-rules.pro` — Shared release R8 rules for all flavors. In addition to
    the pre-existing library keeps (OkHttp, Ktor, Jaudiotagger, Coil loaders,
    `com.ssilencce.core.model.**` serialization models), carries the NewPipeExtractor/
    Rhino block (run 12): keep `org.mozilla.javascript.**` +
    `org.mozilla.classfile.ClassFileWriter` (NewPipe deciphering uses Rhino
    reflectively) and `org.schabi.newpipe.extractor.timeago.patterns.**` (loaded by
    locale name), and dontwarn the desktop-JDK classes Rhino references but Android
    lacks (`java.beans.**`, `javax.script.**`, `jdk.dynalink.**`,
    `org.mozilla.javascript.tools.**`). The block is a no-op on `playstore`, which
    ships neither NewPipe nor Rhino. The LAME JNI bridge needs no app-level rule: it is
    kept by `lib-encoder-lame/consumer-rules.pro`.
- `docs/FEATURES.md` — no change (no user-facing behavior change; minify stays enabled).
- `docs/MISSING_FEATURES.md` — no change.
- `docs/architecture/ADR-*.md` — no new ADR (standard documented library consumer
  rules, not an architectural decision); ADR-085 unchanged.
- `docs/agents/domain.md` — no change (ADR count unchanged).
- `AGENTS.md` — optional one-liner in the `app/build.gradle.kts` root bullet:
  "the shared `app/proguard-rules.pro` carries the NewPipe/Rhino R8 keeps for the
  github/fdroid downloads dependency (no-op on playstore)".

## Decisions

- Rules placed in the shared `app/proguard-rules.pro` rather than per-flavor files:
  the brief allows it, AGP has no automatic `src/<flavor>/proguard-rules.pro` pickup
  for app modules, and keep/dontwarn rules naming absent classes are no-ops on
  `playstore` (verified green). Minification/obfuscation remain globally enabled.
- `-dontwarn jdk.dynalink.**` goes one step beyond the README set: the first build
  iteration proved Rhino's optimizer references these JDK-internal invokedynamic
  classes and R8 fails the build on them; NewPipe's Android deciphering path never
  loads them (same suppression the upstream NewPipe app ships).
