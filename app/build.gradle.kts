plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
}
android {
    namespace = "com.example.healthhub"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.example.healthhub"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.runtime)
    implementation(libs.coroutines)
    implementation(libs.health)
    testImplementation(libs.junit)
}
