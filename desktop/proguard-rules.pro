-dontobfuscate
-dontoptimize
-keepattributes *Annotation*,InnerClasses,Signature,EnclosingMethod,SourceFile,LineNumberTable

# Entry point
-keep class com.vocabolt.desktop.MainKt { public static void main(java.lang.String[]); }

# Keep Kotlinx Serialization
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.snapword.app.**$$serializer { *; }
-keep,includedescriptorclasses class com.vocabolt.desktop.**$$serializer { *; }
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> { static <1>$Companion Companion; }
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1>$Companion { kotlinx.serialization.KSerializer serializer(...); }

# JNA & Win32 structs/callbacks
-keep class com.sun.jna.** { *; }
-keep interface com.sun.jna.** { *; }
-keep class * extends com.sun.jna.Structure { *; }
-keep class * implements com.sun.jna.Callback { *; }
-keep class * implements com.sun.jna.Library { *; }
-keep class * implements com.sun.jna.win32.StdCallLibrary { *; }
-keep class com.vocabolt.desktop.platform.** { *; }
-dontwarn com.sun.jna.**

# SQLite JDBC
-keep class org.sqlite.** { *; }
-dontwarn org.sqlite.**

# Compose Desktop & Skiko
-keep class org.jetbrains.skiko.** { *; }
-keep class org.jetbrains.skia.** { *; }
-keep class androidx.compose.** { *; }
-dontwarn org.jetbrains.skiko.**
-dontwarn org.jetbrains.skia.**

# OkHttp & Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn kotlinx.coroutines.**

# ZXing QR decoding & JDK HttpServer
-keep class com.google.zxing.qrcode.** { *; }
-dontwarn com.google.zxing.**
-dontwarn com.sun.net.httpserver.**
