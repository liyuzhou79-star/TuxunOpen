plugins {
    id("com.android.application")
    // AGP 9 has Kotlin built in: applying org.jetbrains.kotlin.android
    // is rejected outright; only the Compose compiler plugin stays.
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.tuxunopen.android"
    // BOM 2026.11.01 (Compose 1.13) requires compileSdk 37.1 and
    // AGP >= 9.3.1 (Beta M2E proven combo). targetSdk stays 35.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.tuxunopen.android"
        minSdk = 29
        targetSdk = 35
        versionCode = 409
        versionName = "10.187.0"
        resConfigs("en", "zh", "zh-rCN", "zh-rTW", "zh-rHK")
    }

    // Pinned signing for every build: tools/test-signing.keystore is a
    // throwaway TEST key (alias "tuxuntest"), same precedent as the
    // other Tuxun apps, so every CI build shares one certificate and
    // versions always install over each other. CI asserts the APK
    // certificate SHA-256 against this key's fingerprint.
    signingConfigs {
        create("testPin") {
            storeFile = rootProject.file("tools/test-signing.keystore")
            storePassword = "tuxunqr"
            keyAlias = "tuxuntest"
            keyPassword = "tuxunqr"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("testPin")
        }
        release {
            // Hotfix v10.186.0: R8 outlining created unconditional
            // recursion cycles in dex (ix.v <-> ix.h mutual, pj1.h
            // self) even with -dontoptimize, StackOverflowError on
            // entry. Minify/shrink fully off until outlining is
            // proven safe; CI dex guard checks every cycle.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("testPin")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "DebugProbesKt.bin"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20210307")
}
