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

// Shared signing key committed to the repo so every build (local debug, CI
// feature-branch debug, tagged release APK) is signed with the same key and
// Android treats them as updates rather than different apps. Password is
// intentionally non-secret — anyone with repo access can re-sign, which is
// acceptable for this project.
val sharedKeystoreFile = rootProject.file("app/spotifeye.keystore")

android {
    namespace = "com.spotifeye.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.spotifeye.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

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
            "GITHUB_REPO",
            "\"${localProperties.getProperty("GITHUB_REPO", "")}\""
        )
    }

    signingConfigs {
        if (sharedKeystoreFile.exists()) {
            create("shared") {
                storeFile = sharedKeystoreFile
                storePassword = "spotifeye"
                keyAlias = "spotifeye"
                keyPassword = "spotifeye"
            }
        }
    }

    buildTypes {
        debug {
            if (sharedKeystoreFile.exists()) {
                signingConfig = signingConfigs.getByName("shared")
            }
        }
        release {
            if (sharedKeystoreFile.exists()) {
                signingConfig = signingConfigs.getByName("shared")
            }
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
