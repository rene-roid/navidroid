plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "xyz.yuuki.navidroid"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "xyz.yuuki.navidroid"
        minSdk = 28
        targetSdk = 37
        versionCode = 9
        versionName = "1.6.0"
    }

    flavorDimensions += "target"
    productFlavors {
        // What GitHub releases ship.
        create("github") {
            dimension = "target"
        }
        // The Xiaomi 17 Pro's rear screen only plays along with a fixed list of music-app packages, so this build borrows one.
        create("xiaomi") {
            dimension = "target"
            applicationId = "com.netease.cloudmusic"
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("debug")
            optimization {
                enable = true
                keepRules { files.add(file("keep-rules.pro")) }
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        // Robolectric reads the app's own manifest and resources.
        unitTests.isIncludeAndroidResources = true
    }
    lint {
        // Media3's offline/cache APIs are all marked unstable; we use them deliberately.
        disable += "UnsafeOptInUsageError"
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.icons)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.media3.okhttp)
    implementation(libs.navigation3.ui)
    implementation(libs.coil.compose)
    implementation(libs.coil.okhttp)
    implementation(libs.palette)
    implementation(libs.glance.appwidget)
    implementation(libs.backdrop)
    testImplementation(libs.junit)
    // Android's org.json is a stub in local unit tests; the real one runs the parsers.
    testImplementation(libs.json)
    // The app itself against a server that misbehaves on cue: downloads, saved answers and what plays when the network goes.
    testImplementation(libs.robolectric)
    testImplementation(libs.mockwebserver)
}
