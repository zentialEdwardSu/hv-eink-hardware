import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.library)
}

val javaVersion = JavaVersion.toVersion(libs.versions.java.get())

android {
  namespace = "com.betterhv.eink.hanvon"
  compileSdk = libs.versions.compileSdk.get().toInt()
  defaultConfig {
    minSdk = libs.versions.minSdk.get().toInt()
  }
  testOptions.unitTests.isReturnDefaultValues = true
  compileOptions {
    sourceCompatibility = javaVersion
    targetCompatibility = javaVersion
  }
}

kotlin {
  compilerOptions { jvmTarget.set(JvmTarget.fromTarget(libs.versions.java.get())) }
}

dependencies {
  api(project(":hardware-api"))
  compileOnly(project(":hanvon-stubs"))
  implementation(libs.androidx.core.ktx)
  testImplementation(libs.junit)
}
