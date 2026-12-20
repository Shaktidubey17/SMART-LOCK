# Keep Room-generated database implementations.
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep the accessibility service and receiver entry points referenced from the manifest.
-keep class com.smartlock.app.applock.** { *; }
