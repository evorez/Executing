# EXECUTING ProGuard / R8 rules
-keepattributes SourceFile,LineNumberTable
-keep class com.evorez.executing.data.backup.** { *; }
-keep class com.evorez.executing.data.templates.** { *; }
-keep class com.evorez.executing.platform.notifications.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
