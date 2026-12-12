# EXECUTING ProGuard / R8 rules
-keepattributes SourceFile,LineNumberTable
-keep class in.evorez.executing.data.backup.** { *; }
-keep class in.evorez.executing.data.templates.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
