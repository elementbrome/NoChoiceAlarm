plugins {
    id("com.android.application")
}

val facePreview = providers.gradleProperty("facePreview").orNull == "true"

android {
    sourceSets.getByName("main").java.srcDir(if (facePreview) "src/preview/java" else "src/standard/java")
    namespace = "com.qralarm.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.qralarm.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 21
        versionName = "1.8.0-beta06"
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
    if (facePreview) {
        implementation("com.google.mlkit:face-detection:16.1.7")
    }
    implementation("com.google.zxing:core:3.5.4")
}
