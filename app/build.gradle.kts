plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.multiverse.continuity"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.multiverse.continuity"
        minSdk = 26
        targetSdk = 35
        versionCode = 100110
        versionName = "10.1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val envKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH") ?: ""
    val envKeystoreFile = if (envKeystorePath.isNotBlank()) file(envKeystorePath) else file("nonexistent.jks")
    val bundledOtaKeystore = file("keystore/multiverse-ota.jks")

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

    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
        arg("room.incremental", "true")
        arg("room.generateKotlin", "true")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Room local split database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // WorkManager & DataStore
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)

    // Retrofit + OkHttp + Kotlinx Serialization
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // Pixel Watch 4 Wearable Data Layer sync
    implementation(libs.play.services.wearable)

    // Poster rendering & Jetpack Baseline Profile ART installer
    implementation(libs.coil.compose)
    implementation(libs.androidx.profileinstaller)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
