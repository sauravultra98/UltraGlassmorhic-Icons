plugins {
    id("com.android.application")
}

val otaVersionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 2
val otaVersionName = (project.findProperty("versionName") as String?) ?: "2.0.0"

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

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
