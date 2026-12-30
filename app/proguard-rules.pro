# Preserve model classes used with serialization or reflection
-keep class externius.rdmg.models.** { *; }

# Preserve line numbers and source files for crash reporting
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature
-keepattributes *Annotation*

# Strip verbose/debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
