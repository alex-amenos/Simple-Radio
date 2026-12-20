# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html
-printconfiguration ./build/reports/proguard/proguard-merged-config.txt

# Fixes CompositionLocal LocalLifecycleOwner not present errors when using Lifecycle
-if public class androidx.compose.ui.platform.AndroidCompositionLocals_androidKt {
    public static *** getLocalLifecycleOwner();
}
-keep public class androidx.compose.ui.platform.AndroidCompositionLocals_androidKt {
    public static *** getLocalLifecycleOwner();
}

# Readable crash reports: without these the stack traces a user sends have no file or line numbers.
# The names are still obfuscated, so keep the mapping.txt of every release (CI uploads it) to read them with R8 retrace.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
