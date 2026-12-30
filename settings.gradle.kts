pluginManagement {
    repositories {
        // Listed first so that :core also builds where Google's repository isn't reachable.
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        if (providers.gradleProperty("coreOnly").isPresent) maven("https://plugins.gradle.org/m2/")
        google()
        mavenCentral()
    }
}

rootProject.name = "enough"

include(":core")

// `-PcoreOnly` builds and tests the rules engine on any machine with a JDK, without the Android SDK.
if (providers.gradleProperty("coreOnly").isPresent) {
    rootProject.buildFileName = "core-only.gradle.kts"
} else {
    include(":app")
}

// `-Pstandins` adds the small apps that the emulator tests open. Nobody else needs to build them.
if (providers.gradleProperty("standins").isPresent) {
    include(":testing:plain", ":testing:floating", ":testing:reels")
}
