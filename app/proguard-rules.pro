# Keep annotations, Kotlin metadata, generic signatures & line numbers
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations,SourceFile,LineNumberTable
-keep class kotlin.Metadata { *; }

# Kotlinx Serialization
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,includedescriptorclasses class com.zuuvio.app.model.** { *; }
-keepclassmembers class **$Companion {
    *** serializer(...);
}
-keepclassmembers class *$$serializer {
    *;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# JNI native methods (libtorrent4j, quickjs-kt, zstd-kmp)
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
-keep class org.libtorrent4j.** { *; }
-keep class com.dokar.quickjs.** { *; }
-keep class com.zuuvio.app.nuvio.** { *; }
-keep class com.zuuvio.app.cs.** { *; }

# WebView JS interfaces
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep shrinking/obfuscation enabled, skip optimization passes that can break .cs3 DEX interface shims
-dontoptimize

# CloudStream .cs3 plugins use PathClassLoader at runtime and link against these APIs + stdlib/coroutines
-keep class com.lagradost.** { *; }
-keep interface com.lagradost.** { *; }
-keepclassmembers class * extends com.lagradost.cloudstream3.plugins.Plugin { *; }
-keepclassmembers class * extends com.lagradost.cloudstream3.plugins.BasePlugin { *; }
-keep class androidx.appcompat.** { *; }
-keep class com.google.android.material.** { *; }
-keep class com.zuuvio.app.cs.** { *; }
-keep interface com.zuuvio.app.cs.** { *; }
-keep,allowoptimization class kotlin.** { public protected *; }
-keep,includedescriptorclasses class kotlinx.coroutines.** { *; }
-keep,includedescriptorclasses class kotlin.coroutines.** { *; }
-keep,includedescriptorclasses class kotlin.jvm.** { *; }
-keep,includedescriptorclasses class kotlin.text.** { *; }
-keep,includedescriptorclasses class kotlin.collections.** { *; }
-keep,includedescriptorclasses class kotlin.sequences.** { *; }
-keep,includedescriptorclasses class kotlin.ranges.** { *; }
-keep,includedescriptorclasses class kotlin.io.** { *; }
-keep,includedescriptorclasses class kotlin.concurrent.** { *; }
-keep,includedescriptorclasses class kotlin.math.** { *; }
-keep,includedescriptorclasses class kotlin.comparisons.** { *; }
-keep,includedescriptorclasses class kotlin.time.** { *; }
-keep,includedescriptorclasses class kotlin.Result* { *; }
-keep,includedescriptorclasses class kotlin.Pair { *; }
-keep,includedescriptorclasses class kotlin.Triple { *; }
-keep class com.fasterxml.jackson.** { *; }
-keep interface com.fasterxml.jackson.** { *; }
-keep class com.google.gson.** { *; }
-keep interface com.google.gson.** { *; }
-keep class org.jsoup.** { *; }
-keep interface org.jsoup.** { *; }
-keep class org.json.** { *; }
-keep class io.ktor.** { *; }
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keep class okio.** { *; }
-keep interface okio.** { *; }
-keep class kotlinx.serialization.** { *; }
-keep interface kotlinx.serialization.** { *; }
-keep class com.uwetrottmann.tmdb2.** { *; }
-keep interface com.uwetrottmann.tmdb2.** { *; }
-keep class kotlinx.datetime.** { *; }
-keep interface kotlinx.datetime.** { *; }
-keep class org.schabi.newpipe.extractor.** { *; }
-keep interface org.schabi.newpipe.extractor.** { *; }
-keep,includedescriptorclasses class fi.iki.elonen.** { *; }
-keep,includedescriptorclasses class me.xdrop.** { *; }
-keep,includedescriptorclasses class org.mozilla.** { *; }
-keep,includedescriptorclasses class com.faendir.** { *; }
-keep class com.zuuvio.app.data.remote.** { *; }

# Optional desktop / JVM dependencies referenced inside third-party libs
-dontwarn java.lang.instrument.**
-dontwarn java.lang.management.**
-dontwarn java.beans.**
-dontwarn javax.**
-dontwarn sun.misc.**
-dontwarn sun.security.**
-dontwarn org.slf4j.**
-dontwarn org.codehaus.**
-dontwarn org.mozilla.**
-dontwarn com.sun.jna.**
-dontwarn io.netty.**
-dontwarn kotlin.reflect.**
-dontwarn org.jsoup.**
-dontwarn com.fasterxml.jackson.**
-dontwarn com.google.gson.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn io.ktor.**
-dontwarn com.lagradost.**
-dontwarn org.libtorrent4j.**
-dontwarn com.dokar.quickjs.**
-dontwarn dev.chrisbanes.haze.**
-dontwarn kotlinx.coroutines.**
-dontwarn me.xdrop.**
-dontwarn com.faendir.**
