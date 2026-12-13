plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.garaj.widget"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.garaj.widget"
        minSdk = 26
        targetSdk = 35
        // every GitHub build gets a higher number, so the phone treats it as an update
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt() + 100
        versionName = "1." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }
    // the build machine keeps one debug key (see the workflow); every APK is signed with it so updates install
    // Signing: the permanent key from GitHub secrets (GARAJ_KEYSTORE) when it is set, otherwise the build machine's cached debug key.
    // The same signature on every build is what lets an update install over the old app.
    val ksPath = System.getenv("GARAJ_KS")
    signingConfigs {
        getByName("debug") {
            storeFile = file(System.getProperty("user.home") + "/.android/debug.keystore")
        }
        if (ksPath != null) create("garaj") {
            storeFile = file(ksPath)
            storePassword = System.getenv("GARAJ_KS_PASS")
            keyAlias = "garaj911"
            keyPassword = System.getenv("GARAJ_KS_PASS")
        }
    }
    buildTypes {
        debug { if (ksPath != null) signingConfig = signingConfigs.getByName("garaj") }
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
}
