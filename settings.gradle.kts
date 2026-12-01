pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "MicroMind"

// Pure-Kotlin game logic (Kotlin Multiplatform: JVM + iOS). No Android SDK needed.
include(":core")

// Android-dependent modules. Included only when an Android SDK is available
// (Android Studio writes local.properties; CI sets ANDROID_HOME).
// Force-skip with -PcoreOnly=true.
val hasSdk = file("local.properties").exists() ||
    System.getenv("ANDROID_HOME") != null ||
    System.getenv("ANDROID_SDK_ROOT") != null
if (hasSdk && providers.gradleProperty("coreOnly").orNull != "true") {
    // Shared Compose Multiplatform UI (Android, iOS, desktop).
    include(":composeApp")
    // Android launcher for composeApp.
    include(":androidApp")
    // Current Android-only app. Stays the shipping app until Phase 4 moves its UI into composeApp.
    include(":app")
}
