import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) load(file.inputStream())
}

android {
    namespace = "com.spotifeye.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.spotifeye.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"

        buildConfigField(
            "String",
            "SPOTIFY_CLIENT_ID",
            "\"${localProperties.getProperty("SPOTIFY_CLIENT_ID", "")}\""
        )
        buildConfigField(
            "String",
            "SPOTIFY_REDIRECT_URI",
            "\"${localProperties.getProperty("SPOTIFY_REDIRECT_URI", "spotifeye://callback")}\""
        )
        buildConfigField(
            "String",
            "GH_REPO",
            "\"${localProperties.getProperty("GH_REPO", "")}\""
        )
    }

    signingConfigs {
        // Stable debug keystore committed to the repo so every CI run produces
        // APKs with the same signature. This lets:
        //   (a) Android install them (unsigned APKs are always rejected)
        //   (b) new builds update previous installs without uninstall-first
        // A debug keystore is not a secret — the password is the Android SDK default.
        // This is NOT a production/Play Store signing config.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Sign the release build with the same debug keystore. Makes APKs
            // installable and update-compatible with the debug builds. When you're
            // ready to publish to the Play Store, swap this for a real release
            // signingConfig backed by GitHub secrets.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Spotify Android SDK (download AAR from https://github.com/nickyrabit/spotify-android-sdk/releases)
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.aar"))))

    // AndroidX Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)

    // Image Loading
    implementation(libs.coil.compose)

    // Security
    implementation(libs.security.crypto)

    // Chrome Custom Tabs
    implementation(libs.browser)

    // Coroutines
    implementation(libs.coroutines.android)
}
