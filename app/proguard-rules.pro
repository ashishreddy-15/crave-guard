# Keep enum names & valueOf() used by Room TypeConverters and DataStore serialization
-keepclassmembers enum com.ashish.foodhabitcontroller.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Room database & entity constructors
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
