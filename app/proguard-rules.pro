# Kith Release R8 / ProGuard Rules

# Preserve stack trace metadata and generic/annotation info for Firestore & Coroutines
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Preserve @Keep annotated classes and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Preserve Firestore POJO models used with toObject() / toObjects() reflection
-keep class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.model.** {
    public <init>(...);
    *;
}

# Preserve BuildConfig and public components
-keep class com.example.BuildConfig { *; }
-keep public class com.example.MainActivity
-keep public class com.example.data.KithMessagingService
-keep public class com.example.data.VideoUploadService
-keep public class com.example.data.KithBackgroundCheckService
-keep public class com.example.widget.** { *; }

# Firebase Firestore / Auth / Messaging / AppCheck
-keepattributes Exceptions
-keepclassmembers class * extends com.google.firebase.firestore.DocumentSnapshot { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# AndroidX Credentials & Google Sign-In
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**

# OSMDroid map overlays and tile providers
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# OkHttp / Okio optional platform warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Coil image loading
-keep class coil.** { *; }
-dontwarn coil.**

# ZXing QR generation
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# DataStore Preferences protobuf internals
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Suppress harmless SLF4J / annotation warnings from transitive deps
-dontwarn org.slf4j.**
-dontwarn java.lang.invoke.**

