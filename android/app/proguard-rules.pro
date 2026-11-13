# KawaAI ProGuard rules

# Keep Compose runtime metadata
-keep class androidx.compose.** { *; }

# Supabase / Ktor serialization
-keepattributes Signature
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase { *; }

# Hilt
-keep class dagger.hilt.** { *; }
