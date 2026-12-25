plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.shadowxr.maxray"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.shadowxr.maxray"

        minSdk = 26
        targetSdk = 35

        versionCode = 2
        versionName = "1.0.1"
    }

    signingConfigs {
        create("release") {
            val keystorePath =
                System.getenv("ANDROID_KEYSTORE_PATH")

            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)

                storePassword =
                    System.getenv("ANDROID_KEYSTORE_PASSWORD")

                keyAlias =
                    System.getenv("ANDROID_KEY_ALIAS")

                keyPassword =
                    System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )

            if (!System.getenv(
                    "ANDROID_KEYSTORE_PATH"
                ).isNullOrBlank()
            ) {
                signingConfig =
                    signingConfigs.getByName("release")
            }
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
    implementation("com.google.androidbrowserhelper:androidbrowserhelper:2.8.0")
}
