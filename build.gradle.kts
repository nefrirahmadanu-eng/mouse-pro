plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.nefz.mousepro"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.nefz.mousepro"
        minSdk = 23
        targetSdk = 28
        versionCode = 13
        versionName = "2.3"
    }
}


dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
