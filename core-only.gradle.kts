// The root build file for `-PcoreOnly`: the same plugins without Android's, which come from Google's repository.
plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
