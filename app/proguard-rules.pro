# Proguard / R8 rules for BlockForge

# Preserve JNI boundary methods and classes
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class io.github.greygrudge.blockforge.engine.PtyNative { *; }

# Preserve kotlinx.serialization metadata without blocking R8 optimization on models
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers,includedescriptorclasses class io.github.greygrudge.blockforge.**$$serializer {
    *;
}
-keepclassmembers class io.github.greygrudge.blockforge.** {
    *** Companion;
}
-keepclassmembers enum io.github.greygrudge.blockforge.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# OkHttp & Okio rules
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Coroutines rules
-dontwarn kotlinx.coroutines.**

# Compose ships its own consumer ProGuard rules; only suppress optional tooling warnings
-dontwarn androidx.compose.**
