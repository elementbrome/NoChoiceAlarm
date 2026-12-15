plugins {
    id("com.android.application")
}

android {
    namespace = "com.qralarm.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.qralarm.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 14
        versionName = "1.6.0"

        val testPalettes = providers.gradleProperty("testPalettes").orNull == "true"
        buildConfigField("boolean", "TEST_PALETTES", testPalettes.toString())
    }

    buildFeatures { buildConfig = true }

    // No encrypted dependency metadata in the APK (recommended by F-Droid).
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("NOCHOICE_KEYSTORE_PATH")
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("NOCHOICE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NOCHOICE_KEY_ALIAS")
                keyPassword = System.getenv("NOCHOICE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (!System.getenv("NOCHOICE_KEYSTORE_PATH").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

dependencies {
    implementation("com.google.zxing:core:3.5.4")
}
