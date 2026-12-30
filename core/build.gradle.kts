import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        allWarningsAsErrors = true
    }
}

tasks.test {
    // A test compares its numbers, so a change there has to run the tests again.
    inputs.file(rootDir.resolve("server/src/sync/limits.ts"))
}

dependencies {
    api(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
