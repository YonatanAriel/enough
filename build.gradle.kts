// Loading every plugin here once puts them on one classpath: the Compose plugin has to see the Android plugin, and the
// Kotlin that is built into the Android plugin takes its version from the other Kotlin plugins.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
