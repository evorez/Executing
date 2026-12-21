# EXECUTING ProGuard / R8 rules
-keepattributes SourceFile,LineNumberTable

# Backup, templates, notifications, and database entities/models
-keep class in.evorez.executing.data.backup.** { *; }
-keep class in.evorez.executing.data.templates.** { *; }
-keep class in.evorez.executing.data.db.** { *; }
-keep class in.evorez.executing.data.preferences.AppSettings { *; }
-keep class in.evorez.executing.data.preferences.AppSettings$** { *; }
-keep class in.evorez.executing.domain.model.** { *; }
-keep class in.evorez.executing.platform.notifications.** { *; }

# Jetpack WorkManager workers
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Jetpack Glance widgets & ActionCallback reflective instantiation
-keep class in.evorez.executing.widget.** { *; }
-keep class in.evorez.executing.ui.components.widgets.** { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    public <init>();
}

# kotlinx.serialization support under R8 full mode
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class * extends kotlinx.serialization.KSerializer {
    *;
}
-keepclassmembers class * {
    static ** Companion;
}
-keepclassmembers class **$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class in.evorez.executing.**$$serializer { *; }

# Offline Tesseract4Android JNI bridge (Tesseract OCR / Leptonica / PageIterator / ResultIterator)
-keep class com.googlecode.tesseract.android.** { *; }
