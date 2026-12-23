plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.ipguard.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.ipguard.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "2.0.0"
    }
}
dependencies { implementation("com.wireguard.android:tunnel:1.0.20260102") }
