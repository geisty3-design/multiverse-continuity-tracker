plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.multiverse.continuity.watch"
    compileSdk = 35

    defaultConfig {
        // Shares applicationId with :app so Google Wearable Data Layer syncs phone <-> watch
        applicationId = "com.multiverse.continuity"
        minSdk = 30
        targetSdk = 35
        versionCode = 100111
        versionName = "10.1.1"
    }

    val envKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH") ?: ""
    val envKeystoreFile = if (envKeystorePath.isNotBlank()) file(envKeystorePath) else file("nonexistent.jks")
    val bundledOtaKeystore = file("../app/keystore/multiverse-ota.jks")

    val useEnvKeystore = envKeystoreFile.exists()
    val activeKeystoreFile = when {
        useEnvKeystore -> envKeystoreFile
        bundledOtaKeystore.exists() -> bundledOtaKeystore
        else -> null
    }
    val activeKeystorePass = if (useEnvKeystore) {
        System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: ""
    } else {
        "multiversepixel"
    }
    val activeKeyAlias = if (useEnvKeystore) {
        System.getenv("ANDROID_KEY_ALIAS") ?: "multiverseota"
    } else {
        "multiverseota"
    }

    signingConfigs {
        create("release") {
            if (activeKeystoreFile != null) {
                storeFile = activeKeystoreFile
                storePassword = activeKeystorePass
                keyAlias = activeKeyAlias
                keyPassword = activeKeystorePass
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            if (activeKeystoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        release {
            isMinifyEnabled = false
            signingConfig = if (activeKeystoreFile != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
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
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.wearable)
    implementation(libs.androidx.wear.complications.ktx)
    implementation(libs.androidx.wear.tiles)
    implementation(libs.androidx.wear.protolayout)
    implementation(libs.androidx.wear.protolayout.expression)
    implementation(libs.guava.android)
}
