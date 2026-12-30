# PlayR ProGuard / R8 keep rules

# Keep native FFmpeg / nextlib-media3ext JNI bridges and renderer factory
-keep class io.github.anilbeesetti.nextlib.** { *; }
-dontwarn io.github.anilbeesetti.nextlib.**

# Keep Media3 ExoPlayer reflection-loaded components & extension renderers
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# OkHttp & DNS-over-HTTPS optional platform integrations
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Room generated implementations
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep AndroidX Compose / Activity line numbers for readable crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
