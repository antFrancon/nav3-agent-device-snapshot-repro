// Versions match the reporting project's toolchain (the one that triggers the bug):
// AGP 8.13.2 · Kotlin 2.4.0 · Navigation 3 1.0.1 · Compose BOM 2026.06.01.
plugins {
  id("com.android.application") version "8.13.2" apply false
  id("org.jetbrains.kotlin.android") version "2.4.0" apply false
  id("org.jetbrains.kotlin.plugin.compose") version "2.4.0" apply false
  // Nav3 back-stack keys are @Serializable NavKeys (saved across config change / process death).
  id("org.jetbrains.kotlin.plugin.serialization") version "2.4.0" apply false
}
