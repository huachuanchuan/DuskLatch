# Conscrypt's legacy socket adapters target pre-Android 5 platform internals.
# They are not used by the API 30+ setup flow.
-dontwarn com.android.org.conscrypt.SSLParametersImpl
-dontwarn org.apache.harmony.xnet.provider.jsse.SSLParametersImpl

# Java entry points consumed by the dependency's native library.
-keep class io.github.muntashirakon.crypto.spake2.** { *; }
