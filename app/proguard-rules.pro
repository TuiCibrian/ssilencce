# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /Users/hemanths/Library/Android/sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Add any project specific keep options here:

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

-dontwarn java.lang.invoke.*
-dontwarn **$$Lambda$*
-dontwarn javax.annotation.**
-dontwarn org.commonmark.ext.gfm.strikethrough.**

-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# With R8 full mode generic signatures are stripped for classes that are not
# kept. Suspend functions are wrapped in continuations where the type argument
# is used.
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

-keep class * extends coil3.util.DecoderServiceLoaderTarget { *; }
-keep class * extends coil3.util.FetcherServiceLoaderTarget { *; }

# OkHttp
-keepattributes Signature
-keepattributes *Annotation*
-keep interface com.squareup.okhttp3.** { *; }
-dontwarn com.squareup.okhttp3.**

# Ktor (workaround for AGP 8.8.0)
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.slf4j.impl.StaticLoggerBinder

#-dontwarn
#-ignorewarnings

#Jaudiotagger
-dontwarn org.jaudiotagger.**
-dontwarn org.jcodec.**
-keep class org.jaudiotagger.** { *; }
-keep class org.jcodec.** { *; }

# NewPipeExtractor + Rhino (github/fdroid downloads only; no-op on playstore,
# which ships neither dependency). NewPipe runs YouTube player deciphering
# through Rhino's JavaScript engine, which uses its classes reflectively, so
# they must survive shrinking and obfuscation (rules documented in the
# NewPipeExtractor README). The dontwarn entries cover desktop-JDK classes
# Rhino references but Android does not provide (java.beans introspection used
# by JavaToJSONConverters, javax.script from rhino-engine).
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn org.mozilla.javascript.tools.**
# Rhino's optimizer links against JDK-internal invokedynamic support
# (jdk.dynalink) that Android does not provide; NewPipe's Android
# deciphering path never loads those classes. Without this, R8 fails
# the build on the missing dynalink classes.
-dontwarn jdk.dynalink.**
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
# Loaded reflectively by locale name (PatternsManager); stripping or renaming
# them silently empties the time-ago patterns for that locale.
-keep class org.schabi.newpipe.extractor.timeago.patterns.** { *; }
# Keep the extractor itself unobfuscated/unshrunk: its YouTube parsing,
# player-JS extraction and throttling paths rely on internal class/member
# names and generated protobuf types that vary per URL shape; release R8
# must behave exactly like the debug build for every YouTube link.
-keep class org.schabi.newpipe.extractor.** { *; }

-keepclassmembers enum * { *; }
-keepattributes *Annotation*, Signature, Exception
-keepnames class androidx.navigation.fragment.NavHostFragment
-keep class * extends androidx.fragment.app.Fragment{}
-keepnames class * extends android.os.Parcelable
-keepnames class * extends java.io.Serializable
-keep class com.google.android.material.bottomsheet.** { *; }
-keep class com.google.android.material.transition.** { *; }

-keep class com.ssilencce.ui.component.base.** { *; }
-keep class com.ssilencce.ui.screen.player.styles.** { *; }

-keep class com.ssilencce.core.model.** { *; }
-keep class com.ssilencce.data.local.room.LyricsEntity { *; }
-keep class com.ssilencce.data.remote.deezer.model.** { *; }
-keep class com.ssilencce.data.remote.lastfm.model.** { *; }
-keep class com.ssilencce.data.remote.listenbrainz.model.** { *; }
-keep class com.ssilencce.data.remote.lyrics.model.** { *; }
-keep class com.ssilencce.data.local.search.** { *; }
-keep class com.ssilencce.data.model.search.** { *; }
-keep class com.ssilencce.data.model.replaygain.** { *; }

# Hide an annoying compilation warning
# http://stackoverflow.com/questions/3308010/what-is-the-ignoring-innerclasses-attribute-warning-output-during-compilation
-keepattributes EnclosingMethod