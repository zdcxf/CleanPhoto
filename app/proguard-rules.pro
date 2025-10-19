# Proguard rules for release. Keep Compose runtime and necessary classes minimal.
# See https://developer.android.com/jetpack/compose/optimize for details

# Keep class names for composables used in previews (not required for release)
# -keep class * extends androidx.compose.ui.tooling.preview.PreviewParameterProvider { *; }

# Keep kotlinx coroutines debug probes (optional)
# -keep class kotlinx.coroutines.debug.* { *; }

# Keep navigation components (safe)
-dontwarn androidx.navigation.**

# Keep accompanist warnings
-dontwarn com.google.accompanist.**

# Keep Coil OkHttp warnings
-dontwarn okhttp3.**
-dontwarn okio.**

# General rules
-keep class kotlinx.coroutines.flow.** { *; }
-keep class kotlin.Metadata { *; }
-keep class kotlin.Unit { *; }

# If using R8 full mode, keep Compose internal
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**
