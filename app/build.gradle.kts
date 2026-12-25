plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// One key for every build, kept in the build cache, so a new APK installs over the old one.
val deskKey = rootProject.file("keystore/desk.jks")
val deskPass = System.getenv("DESK_KEYSTORE_PASS").orEmpty()
val canSign = deskKey.exists() && deskPass.isNotEmpty()

android {
    namespace = "com.kalshi.edge.desk"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.kalshi.edge.desk"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "1.1"
    }

    signingConfigs {
        if (canSign) {
            create("desk") {
                storeFile = deskKey
                storePassword = deskPass
                keyAlias = "desk"
                keyPassword = deskPass
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (canSign) signingConfig = signingConfigs.getByName("desk")
        }
        getByName("release") {
            isMinifyEnabled = false
            if (canSign) signingConfig = signingConfigs.getByName("desk")
        }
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
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
}
