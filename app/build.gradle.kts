import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)    // This applies the Hilt plugin
    kotlin("kapt")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun localProp(key: String): String =
    localProperties.getProperty(key, "").trim()

fun escapeBuildConfigString(value: String): String =
    value.replace("\\", "\\\\").replace("\"", "\\\"")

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

        manifestPlaceholders["MAPS_API_KEY"] = localProp("MAPS_API_KEY")
        buildConfigField("String", "GEOCODING_API_KEY", "\"${escapeBuildConfigString(localProp("GEOCODING_API_KEY"))}\"")
        buildConfigField("String", "SERP_API_KEY", "\"${escapeBuildConfigString(localProp("SERP_API_KEY"))}\"")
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
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    constraints {
        implementation("androidx.concurrent:concurrent-futures:1.2.0")
        implementation("androidx.concurrent:concurrent-futures-ktx:1.2.0")
    }

    implementation(libs.timber)                             // Timber logging

    implementation(libs.accompanist.permissions)            // Accompanist permissions

    implementation(libs.androidx.material.icons.core)       // Material Icons Core
    implementation(libs.androidx.material.icons.extended)   // Material Icons Extended

    implementation(libs.androidx.navigation.compose)        // Navigation Compose

    implementation(libs.hilt.navigation.compose)            // Hilt Navigation Compose
    implementation(libs.hilt.android)                         // Hilt Android
    implementation(libs.play.services.location)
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
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    // Debugging
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}