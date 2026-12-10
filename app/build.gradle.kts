// The Android application: keyboard service and settings screen.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Optional stable debug key. Values come from the environment (GitHub Secrets in CI),
// never from files in the repository. Without them Android's temporary debug key is used.
val debugKeystore: String? = System.getenv("GLASSY_DEBUG_KEYSTORE")?.takeIf { it.isNotBlank() }
val debugPassword: String? = System.getenv("GLASSY_DEBUG_PASSWORD")?.takeIf { it.isNotBlank() }

// Optional real release key, also from the environment only (GitHub Secrets in CI).
val releaseKeystore: String? = System.getenv("GLASSY_RELEASE_KEYSTORE")?.takeIf { it.isNotBlank() }
val releasePassword: String? = System.getenv("GLASSY_RELEASE_PASSWORD")?.takeIf { it.isNotBlank() }
val releaseAlias: String = System.getenv("GLASSY_RELEASE_ALIAS")?.takeIf { it.isNotBlank() } ?: "glassy-release"

android {
    namespace = "com.glassy.keyboard"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.glassy.keyboard"
        minSdk = 26
        targetSdk = 36
        versionCode = 30
        versionName = "1.0.0-rc17"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // R8 also shrinks the emulator test APK of the release build; it reads its own rule list.
        testProguardFiles("proguard-rules.pro")
    }

    // CI can run the emulator tests against the optimized build: -PglassyTestBuild=release
    testBuildType = providers.gradleProperty("glassyTestBuild").getOrElse("debug")

    signingConfigs {
        if (debugKeystore != null && debugPassword != null) {
            getByName("debug") {
                storeFile = file(debugKeystore)
                storePassword = debugPassword
                keyAlias = "glassy-debug"
                keyPassword = debugPassword
            }
        }
    }

    buildTypes {
        release {
            // Smaller and faster: R8 removes unused code, resources are shrunk, the app is not debuggable.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Only when CI runs the emulator tests on this build: keep what the test runner needs inside the app.
            // The release APK that you install is built without this file.
            if (providers.gradleProperty("glassyTestBuild").orNull == "release") {
                proguardFile("proguard-test.pro")
            }
            signingConfig = if (releaseKeystore != null && releasePassword != null) {
                signingConfigs.create("release") {
                    storeFile = file(releaseKeystore)
                    storePassword = releasePassword
                    keyAlias = releaseAlias
                    keyPassword = releasePassword
                }
            } else {
                // No real key: sign with the debug key so the APK can be installed for testing. Not for a store.
                signingConfigs.getByName("debug")
            }
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
    }
}

dependencies {
    implementation(project(":core"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core)

    // Used from Phases 4 to 6. Declared now so the whole version set is verified together.
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.customview)

    testImplementation(libs.junit)

    // Emulator tests only; none of this is packaged in the app.
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.uiautomator)
}
