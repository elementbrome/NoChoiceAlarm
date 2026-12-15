import java.security.MessageDigest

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

        // Temporary palette preview, scoped to a single installation of 1.6.0.
        val preview = providers.gradleProperty("palettePreview").orNull.orEmpty()
        val previewHash = if (versionCode == 14 && preview.matches(Regex("[a-f0-9]{32}"))) {
            MessageDigest.getInstance("SHA-256").digest(preview.toByteArray())
                .joinToString("") { "%02x".format(it) }
        } else ""
        buildConfigField("String", "PREVIEW_HASH", "\"$previewHash\"")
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
