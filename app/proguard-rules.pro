# NFC Pay ProGuard Rules

# Keep Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }

# Keep NFC service classes
-keep class com.nfcpay.app.nfc.** { *; }

# Keep data models
-keep class com.nfcpay.app.data.** { *; }

# Compose
-keep class androidx.compose.** { *; }

# Keep HostApduService implementations
-keep class * extends android.nfc.cardemulation.HostApduService { *; }

# ZXing
-keep class com.google.zxing.** { *; }

# General Android
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
