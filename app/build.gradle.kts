plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.tvlauncher.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.tvlauncher.app"
        minSdk = 21
        targetSdk = 34
        versionCode = (project.findProperty("vcode") as String?)?.toIntOrNull() ?: 2
        versionName = "1.1"
    }
    signingConfigs {
        create("fixed") {
            storeFile = file("launcher.jks")
            storePassword = "launcher123"
            keyAlias = "launcher"
            keyPassword = "launcher123"
        }
    }
    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("fixed") }
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.core:core-ktx:1.13.1")
}
