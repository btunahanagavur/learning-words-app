# Paylaşılan hata kaydında satır numaraları okunabilsin
-keepattributes SourceFile,LineNumberTable

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.snapword.app.**$$serializer { *; }
-keepclassmembers class com.snapword.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.snapword.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database, DAOs, and Entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class com.snapword.app.** { *; }
-keep @androidx.room.Dao interface com.snapword.app.** { *; }
-dontwarn androidx.room.paging.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# WorkManager Workers
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Android Components (Widgets & Popup / TileService / WriteTextActivity)
-keep class com.snapword.app.data.local.**Row { *; }
-keep class com.snapword.app.data.local.*_Impl { *; }
-keep class com.snapword.app.SnapWordApp { *; }
-keep class com.snapword.app.ui.MainActivity { *; }
-keep class com.snapword.app.widget.** { *; }
-keep class com.snapword.app.ui.popup.** { *; }
-dontwarn com.google.zxing.**
