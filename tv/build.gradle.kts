plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.multiverse.continuity.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.multiverse.continuity.tv"
        minSdk = 26
        targetSdk = 35
        versionCode = 100112
        versionName = "10.1.1"
    }

    sourceSets {
        getByName("main") {
            assets.srcDirs("../app/src/main/assets")
        }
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

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp.core)
}
