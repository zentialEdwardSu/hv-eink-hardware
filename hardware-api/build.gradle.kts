import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.library)
}

val javaVersion = JavaVersion.toVersion(libs.versions.java.get())

android {
  namespace = "com.betterhv.eink.api"
  compileSdk = libs.versions.compileSdk.get().toInt()
  defaultConfig {
    minSdk = libs.versions.minSdk.get().toInt()
  }
  compileOptions {
    sourceCompatibility = javaVersion
    targetCompatibility = javaVersion
  }
}

kotlin {
  compilerOptions { jvmTarget.set(JvmTarget.fromTarget(libs.versions.java.get())) }
}
