plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.project365"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.project365"
        minSdk = 26
        targetSdk = 36
        versionCode = 30
        versionName = "3.0.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
dependencies {
    implementation(project(":composeApp"))
    implementation("androidx.activity:activity-compose:1.11.0")
}
