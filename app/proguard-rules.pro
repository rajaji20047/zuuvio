# Keep annotations & generic signatures
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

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

# CloudStream .cs3 plugins use DexClassLoader at runtime and call these APIs
-keep class com.lagradost.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-keep class org.jsoup.** { *; }
-keep class io.ktor.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class fi.iki.elonen.** { *; }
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
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn io.ktor.**
-dontwarn com.lagradost.**
-dontwarn org.libtorrent4j.**
-dontwarn com.dokar.quickjs.**
-dontwarn dev.chrisbanes.haze.**
