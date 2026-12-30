plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.fokus.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fokus.launcher"
        minSdk = 26
        targetSdk = 36
        versionCode = 11
        versionName = "2.7.0"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        getByName("debug") {
            val customKeystorePath = System.getenv("FOKUS_DEBUG_KEYSTORE_PATH")
            if (!customKeystorePath.isNullOrBlank()) {
                val ksFile = file(customKeystorePath)
                if (ksFile.exists()) {
                    storeFile = ksFile
                    storePassword = "android"
                    keyAlias = "androiddebugkey"
                    keyPassword = "android"
                }
            }
        }

        create("playUpload") {
            val playKsPath = System.getenv("FOKUS_PLAY_KEYSTORE_PATH")
            val playKsPass = System.getenv("FOKUS_PLAY_KEYSTORE_PASS")
            val playAlias = System.getenv("FOKUS_PLAY_KEY_ALIAS")
            val playKeyPass = System.getenv("FOKUS_PLAY_KEY_PASS")
            if (!playKsPath.isNullOrBlank() &&
                !playKsPass.isNullOrBlank() &&
                !playAlias.isNullOrBlank() &&
                !playKeyPass.isNullOrBlank()
            ) {
                val ksFile = file(playKsPath)
                if (ksFile.exists()) {
                    storeFile = ksFile
                    storePassword = playKsPass
                    keyAlias = playAlias
                    keyPassword = playKeyPass
                }
            }
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("direct") {
            dimension = "distribution"
            applicationId = "com.fokus.launcher"
            buildConfigField("boolean", "IS_PLAY_DISTRIBUTION", "false")
            signingConfig = signingConfigs.getByName("debug")
        }

        create("play") {
            dimension = "distribution"
            applicationId = "id.tripauzi.fokuslauncher"
            buildConfigField("boolean", "IS_PLAY_DISTRIBUTION", "true")
            val playSigning = signingConfigs.getByName("playUpload")
            if (playSigning.storeFile != null) {
                signingConfig = playSigning
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
}
