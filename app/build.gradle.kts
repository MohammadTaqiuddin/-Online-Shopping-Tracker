plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)    // This applies the Hilt plugin
    kotlin("kapt")
}

android {
    namespace = "com.example.apptest2"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.apptest2"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    implementation(libs.timber)                             // Timber logging

    implementation(libs.accompanist.permissions)            // Accompanist permissions

    implementation(libs.androidx.material.icons.core)       // Material Icons Core
    implementation(libs.androidx.material.icons.extended)   // Material Icons Extended

    implementation(libs.androidx.navigation.compose)        // Navigation Compose

    implementation(libs.hilt.navigation.compose)            // Hilt Navigation Compose
    implementation(libs.hilt.android)
    implementation(libs.play.services.location)                        // Hilt Android
    kapt(libs.hilt.android.compiler)                         // Hilt Android Compiler

    implementation(libs.androidx.lifecycle.viewmodel.compose)// Lifecycle ViewModel Compose

    implementation(libs.androidx.foundation)                 // Compose Foundation

    // Room Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    kapt(libs.androidx.room.compiler)

    // Retrofit and Gson converter
    implementation(libs.retrofit)
    implementation(libs.converter.gson)

    // Google Maps Compose and Play Services Maps
    implementation(libs.maps.compose)
    implementation(libs.play.services.maps)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    // MPAndroidChart
    implementation(libs.mpandroidchart)

    // Kotlin Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Core KTX and Lifecycle
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose BOM and UI
    implementation(libs.material)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    // Debugging
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}