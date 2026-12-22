plugins {
    // AGP 9 compiles Kotlin itself (built-in Kotlin), so no kotlin-android plugin.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.microchallenge.app.android"
    compileSdk {
        version = release(libs.versions.androidCompileSdk.get().toInt()) {
            minorApiLevel = libs.versions.androidCompileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.microchallenge.app"
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        // CI passes these from the git tag (v1.2.3) and run number.
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "0.7.0"
    }

    // Release signing comes from env vars (set by CI from GitHub secrets).
    // Without them, release builds fall back to the debug key: installable, not Play-ready.
    val releaseKeystore = System.getenv("SIGNING_KEYSTORE_PATH")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":composeApp"))
    // Daily reminder rules (DailyReminder, LocalDays), used by the alarm receiver with the UI closed.
    implementation(project(":core"))
    implementation(libs.androidx.activity.compose)
    // Play In-App Review: the rating card is Play's own UI; the app never sees the rating.
    implementation(libs.play.review)
    // Play In-App Updates: offers new versions inside the app (flexible, or immediate for urgent releases).
    implementation(libs.play.app.update)
    // app-update pulls in an old Fragment; 1.3.0+ is needed for the Activity Result launcher.
    implementation(libs.androidx.fragment)
    implementation(libs.kotlinx.coroutines.core)
    // Compose runtime/UI come from composeApp (Compose Multiplatform maps to androidx.compose on Android).
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    debugImplementation(libs.compose.ui.tooling)
}
