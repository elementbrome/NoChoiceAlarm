plugins {
    id("com.android.application")
}

val betaAdmin = providers.gradleProperty("betaAdmin").orNull == "true"

android {

    namespace = "com.qralarm.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.qralarm.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 35
        versionName = "1.8.3-beta02"
        buildConfigField("boolean","ADMIN_PREVIEW",(betaAdmin && versionName!!.contains("-beta")).toString())
    }

    buildFeatures { buildConfig = true }
    testOptions.unitTests.isIncludeAndroidResources = true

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
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    implementation("androidx.core:core:1.13.1")
    implementation("com.google.zxing:core:3.5.4")
}
