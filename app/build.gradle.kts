plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

/** Such as 1.4.2. Only the release workflow sets it; docs/releasing.md explains the numbers. */
val appVersion = providers.environmentVariable("ENOUGH_VERSION").getOrElse("0.0.1")

/** 1.4.2 becomes 1004002, so a higher version always has a higher code. */
fun codeOf(version: String): Int {
    require(version.matches(Regex("""\d{1,3}(\.\d{1,3}){2}"""))) { "ENOUGH_VERSION must look like 1.4.2" }
    return version.split('.').fold(0) { code, part -> code * 1000 + part.toInt() }
}

android {
    namespace = "enough.app"
    // Compose 1.13 asks for 37.1 or newer.
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "enough.app"
        // The oldest version that the emulator tests run on.
        minSdk = 33
        targetSdk = 36
        versionCode = codeOf(appVersion)
        versionName = appVersion
    }

    buildTypes {
        debug { versionNameSuffix = "-test" }
        // Comes out as app-release-unsigned.apk. Gradle never sees the key: scripts/sign-release.sh signs.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            // Lets the tests on the computer read the app's texts and layouts.
            isIncludeAndroidResources = true
            // Robolectric reaches into Java's files, which newer versions of Java close off.
            all { it.jvmArgs("--add-opens=java.base/java.io=ALL-UNNAMED") }
        }
    }

    // "iw" is Hebrew's old code. It has to match the folder values-iw, which every Android version understands.
    androidResources { localeFilters += listOf("en", "iw") }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
