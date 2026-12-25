# Keep Compose runtime & UI metadata clean
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep PhantomLauncher components referenced by AndroidManifest.xml
-keep public class com.example.PhantomApp
-keep public class com.example.MainActivity
-keep public class com.example.BiometricUnlockActivity
-keep public class com.example.service.PhantomAccessibilityService
-keep public class com.example.service.PhantomNotificationService
-keep public class com.example.service.PackageChangeReceiver
-keep public class com.example.service.EdgePanelManager
-keep public class com.example.service.PrivacyBlindOverlayManager
-keep public class com.example.service.FloatingBubbleOverlayManager
-keep public class androidx.core.content.FileProvider
-keep class org.json.** { *; }

# Keep v1.0, v2.0 & v3.0 data models and enums cleanly for R8 release builds
-keep class com.example.data.** { *; }

# Keep DataStore protobuf / preferences runtime safely
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# Keep Biometric API classes
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# Keep crypto & Keystore classes used by AES-256-GCM notes vault and .phantom backup
-keep class javax.crypto.** { *; }
-keep class android.security.keystore.** { *; }

# Keep Kotlin coroutines internal helpers
-dontwarn kotlinx.coroutines.**
-dontwarn org.slf4j.**
