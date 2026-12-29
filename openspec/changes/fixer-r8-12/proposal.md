# fixer-r8-12 — RUN12 release-shrink fixer

## Why

`:app:assembleGithubRelease -PallowDebugSigning=true` fails in
`minifyGithubReleaseWithR8`: R8 reports missing classes
`java.beans.BeanDescriptor/BeanInfo/IntrospectionException/Introspector/PropertyDescriptor`
(referenced from `org.mozilla.javascript.JavaToJSONConverters`) and warns about the
missing service class `META-INF/services/javax.script.ScriptEngineFactory`. Rhino
(`org.mozilla:rhino`/`rhino-engine` 1.8.1) arrives transitively via
NewPipeExtractor v0.27.1 (github/fdroid downloads only) and neither jar ships
consumer ProGuard rules (verified in the Gradle cache: no `proguard`/`consumer`
files in `newpipeextractor-v0.27.1.jar`, `rhino-1.8.1.jar`, `rhino-engine-1.8.1.jar`).

## What Changes

- Add the documented NewPipeExtractor/Rhino R8 rules (ctx7 `/teamnewpipe/newpipeextractor`
  README) plus the missing-class suppressions to the shared `app/proguard-rules.pro`:
  `-dontwarn java.beans.**`, `-dontwarn javax.script.**`,
  `-dontwarn org.mozilla.javascript.tools.**`,
  `-keep class org.mozilla.javascript.** { *; }`,
  `-keep class org.mozilla.classfile.ClassFileWriter`,
  `-keep class org.schabi.newpipe.extractor.timeago.patterns.** { *; }`.
  Rhino is used reflectively by NewPipe's YouTube JS deciphering, so its classes must
  survive shrinking/obfuscation; `java.beans.*`/`javax.script.*` are desktop-JDK
  references Rhino makes but Android does not provide. The timeago pattern classes are
  loaded by locale name reflectively. Rules in the shared file are harmless on
  `playstore`, which has no NewPipe/Rhino dependency (keep/dontwarn for absent classes
  are no-ops).
- No code, behavior, version, dependency, test or locale changes; minify stays enabled.

## Already covered (no change)

- LAME JNI: `lib-encoder-lame/consumer-rules.pro` (wired via
  `consumerProguardFiles("consumer-rules.pro")`) already keeps
  `com.ssilencce.encoder.lame.LameEncoder` and its native methods by name.
- kotlinx-serialization download models live under `com.ssilencce.core.model.download`,
  already kept by `-keep class com.ssilencce.core.model.** { *; }` in
  `app/proguard-rules.pro`; verified in the release `mapping.txt` after the fix.
