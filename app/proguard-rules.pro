# Keep enum names & valueOf() used by Room TypeConverters and DataStore serialization
-keepclassmembers enum com.ashish.foodhabitcontroller.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep DataStore Protobuf-Lite message fields accessed reflectively by MessageSchema
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Keep Room database, generated _Impl class, & entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**
