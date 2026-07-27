# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Keep line numbers so release-build stack traces / crash reports are
# still readable instead of just showing obfuscated method names.
-keepattributes SourceFile,LineNumberTable

# --- Strip debug/info/verbose logging from release builds ---
# Childscreen.kt and others log the child's raw search queries/URLs at
# Log.d level for development. Log.w/Log.e are left in place so genuine
# error diagnostics still show up in crash reports.
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

# --- Firestore model classes ---
# document.toObject(childData::class.java) uses reflection (a public no-arg
# constructor + matching field names) to populate this class. R8 can't see
# that reflection call, so without this rule it may strip/rename fields
# that look "unused" from static analysis and toObject() would silently
# return nulls/defaults in a release build.
-keep class com.example.kodaapplication.Classes.childData { *; }

# --- TensorFlow Lite ---
# The interpreter loads/executes the .tflite graph via JNI; keep its Java
# API surface intact.
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.**