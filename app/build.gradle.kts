plugins {
    id("com.android.application") version "8.7.3"
    id("org.jetbrains.kotlin.android") version "2.0.21"
}

val weatherKey = providers.gradleProperty("OPENWEATHER_API_KEY")
    .orElse(providers.environmentVariable("OPENWEATHER_API_KEY")).orElse("").get().trim()
require(weatherKey.all { it.isLetterOrDigit() }) { "Check OPENWEATHER_API_KEY for extra characters" }

android {
    namespace = "ca.sheridan.studenthub"
    compileSdk = 35
    defaultConfig {
        applicationId = "ca.sheridan.studenthub"
        minSdk = 23
        targetSdk = 34
        buildConfigField("String", "OPENWEATHER_API_KEY", "\"" + weatherKey + "\"")
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures { viewBinding = true; buildConfig = true }
}

dependencies {
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-moshi:2.11.0")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.2")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
}
