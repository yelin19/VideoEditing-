plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.videoediting"
    compileSdk = 35
    buildFeatures { buildConfig = true; compose = true }
    defaultConfig {
        applicationId = "com.example.videoediting"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        val configuredGeminiKey = providers.gradleProperty("GEMINI_API_KEY").orElse(providers.environmentVariable("GEMINI_API_KEY")).getOrElse("")
        buildConfigField("String", "GEMINI_API_KEY", "\"${configuredGeminiKey.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.media3:media3-transformer:1.5.1")
    implementation("androidx.media3:media3-effect:1.5.1")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.19.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
