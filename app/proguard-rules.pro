# EXECUTING ProGuard / R8 rules
-keepattributes SourceFile,LineNumberTable

# Backup, templates, notifications, and database entities/models
-keep class in.evorez.executing.data.backup.** { *; }
-keep class in.evorez.executing.data.cloud.** { *; }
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

# P13 Google Play Billing under R8 full mode. The library reaches its own implementation classes by
# name and parses ProductDetails/Purchase from server JSON, so a stripped or renamed class shows up
# as a device-only crash on the purchase sheet (NoClassDefFoundError / NoSuchMethodError).
-keep class com.android.billingclient.** { *; }
-keep interface com.android.billingclient.** { *; }
-dontwarn com.android.billingclient.**

# P13 billing domain: models cross the gateway boundary and are (de)serialised into the
# per-workspace entitlement cache.
-keep class in.evorez.executing.domain.billing.** { *; }
-keep class in.evorez.executing.data.billing.** { *; }
