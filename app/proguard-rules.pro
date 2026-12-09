# Keep Room and Kotlinx Serialization metadata
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.shoucaimiao.app.**$$serializer { *; }
-keepclassmembers class com.shoucaimiao.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.shoucaimiao.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
