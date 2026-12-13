# Keep source file and line numbers in stack traces.
-keepattributes SourceFile,LineNumberTable

# Room: keep generated database implementations.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-dontwarn androidx.room.paging.**

# Coroutines
-dontwarn kotlinx.coroutines.**

# XmlPullParser (used by the Bible parser)
-dontwarn org.xmlpull.**

# WorkManager instantiates the Verse of the Day workers by class name.
-keep class com.example.biblia.data.votd.VerseOfDayWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.example.biblia.data.votd.VotdWidgetRefreshWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}
