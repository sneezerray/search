# Keep Kotlinx Serialization classes and serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.sneezerray.search.data.sync.**$$serializer { *; }
-keepclassmembers class com.sneezerray.search.data.sync.** { *** Companion; }
-keep,includedescriptorclasses class com.sneezerray.search.updates.**$$serializer { *; }
-keepclassmembers class com.sneezerray.search.updates.** { *** Companion; }

# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep WebView JavascriptInterface methods
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
