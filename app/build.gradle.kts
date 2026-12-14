plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "org.surrel.pie"
    compileSdk = 34

    defaultConfig {
        applicationId = "org.surrel.pie"
        minSdk = 26
        targetSdk = 34
        versionCode = (project.findProperty("pieVersionCode") as String?)?.toIntOrNull() ?: 1
        versionName = (project.findProperty("pieVersionName") as String?) ?: "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
// No dependencies: framework and Kotlin stdlib only.
// Release APKs are signed outside Gradle (see .github/workflows/build.yml).
