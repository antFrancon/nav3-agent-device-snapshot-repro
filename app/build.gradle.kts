import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  id("com.android.application")
  id("org.jetbrains.kotlin.android")
  id("org.jetbrains.kotlin.plugin.compose")
  id("org.jetbrains.kotlin.plugin.serialization")
}

android {
  namespace = "com.example.nav3repro"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.example.nav3repro"
    minSdk = 26
    targetSdk = 35
    versionCode = 1
    versionName = "1.0.0"
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures { compose = true }
}

kotlin { compilerOptions { jvmTarget = JvmTarget.JVM_17 } }

dependencies {
  implementation(platform("androidx.compose:compose-bom:2026.06.01"))
  implementation("androidx.activity:activity-compose:1.13.0")
  implementation("androidx.compose.ui:ui")
  implementation("androidx.compose.material3:material3")

  // Navigation 3 (first-party, back-stack-as-state). NavKeys are @Serializable, hence the
  // serialization plugin + kotlinx-serialization-core. This is the whole surface under test.
  implementation("androidx.navigation3:navigation3-runtime:1.0.1")
  implementation("androidx.navigation3:navigation3-ui:1.0.1")
  implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.10.0")
}
