plugins {
    id("com.android.application")
    id("com.google.devtools.ksp")
}
android {
    namespace = "dev.pachulski.dogwalk"
    compileSdk = 37
    defaultConfig { applicationId = "dev.pachulski.dogwalk"; minSdk = 36; targetSdk = 37 }
}
dependencies {
    implementation("androidx.appfunctions:appfunctions:1.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    ksp("androidx.appfunctions:appfunctions-compiler:1.0.0")
}
