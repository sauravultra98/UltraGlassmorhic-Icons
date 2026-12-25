plugins {
    id("com.android.application")
}

val otaVersionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 25
val otaVersionName = (project.findProperty("versionName") as String?) ?: "5.3.2"
val ksFile = file("ultraglass.keystore")

android {
    namespace = "com.sauravultra.ultraglassmorphic"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sauravultra.ultraglassmorphic"
        minSdk = 24
        targetSdk = 35
        versionCode = otaVersionCode
        versionName = otaVersionName
    }

    signingConfigs {
        create("persistent") {
            if (ksFile.exists()) {
                storeFile = ksFile
                storePassword = System.getenv("KS_PASS") ?: "ultraglass123"
                keyAlias = System.getenv("KS_ALIAS") ?: "ultraglass"
                keyPassword = System.getenv("KS_KEY_PASS") ?: "ultraglass123"
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (ksFile.exists()) {
                signingConfig = signingConfigs.getByName("persistent")
            }
        }
        getByName("release") {
            isMinifyEnabled = false
            if (ksFile.exists()) {
                signingConfig = signingConfigs.getByName("persistent")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
