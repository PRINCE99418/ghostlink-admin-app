# GhostLink Admin - R8 / ProGuard Configuration

# Keep line numbers for crash diagnostics while hiding original file names
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# Keep @Keep annotated Firestore models & their members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * { *; }

# Keep GhostLink Firestore data models intact for serialization/reflection
-keep class com.example.data.model.** { *; }

# Firebase Firestore & Auth reflection/annotations
-keep class com.google.firebase.firestore.** { *; }
-dontwarn com.google.firebase.firestore.**
-keep class com.google.firebase.auth.** { *; }
-dontwarn com.google.firebase.auth.**
-keep class com.google.firebase.Timestamp { *; }
-keep class com.google.firebase.components.** { *; }

# Credential Manager & Google Sign-In
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**

# Coroutines & Play Services
-dontwarn kotlinx.coroutines.**
-keep class com.google.android.gms.common.** { *; }
-keep class com.google.android.gms.tasks.** { *; }
-dontwarn com.google.android.gms.**

# Strip verbose debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
