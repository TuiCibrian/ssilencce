# fixer-r8-12 tasks

- [x] Inspect `app/proguard-rules.pro`, flavor wiring in `app/build.gradle.kts`,
      `gradle/libs.versions.toml` (NewPipeExtractor v0.27.1 github/fdroid only) and
      the cached NewPipe/Rhino jars (no consumer rules shipped).
- [x] Verify documented rules via ctx7 (`/teamnewpipe/newpipeextractor` README:
      keep `org.mozilla.javascript.**` + `ClassFileWriter`, dontwarn
      `org.mozilla.javascript.tools.**`).
- [x] Confirm LAME JNI keep already covered by `lib-encoder-lame/consumer-rules.pro`
      and download serialization models covered by the existing
      `com.ssilencce.core.model.**` keep.
- [x] Add Rhino/NewPipe R8 rules to `app/proguard-rules.pro` (plus
      `-dontwarn jdk.dynalink.**` from the first iteration's generated
      `missing_rules.txt`).
- [x] Verify `:app:assembleGithubRelease -PallowDebugSigning=true` BUILD SUCCESSFUL
      and inspect `mapping.txt`/`seeds.txt`/APK dex (Rhino kept, LameEncoder native
      names kept, download serializers kept, no `missing_rules.txt`).
- [x] Verify `:app:assembleFdroidRelease -PallowDebugSigning=true` BUILD SUCCESSFUL.
- [x] Verify `:app:assemblePlaystoreDebug` still green.
- [x] Self-review diff (only `app/proguard-rules.pro` vs the seeded tree); write
      DOCS_DELTA.md and STATUS.
