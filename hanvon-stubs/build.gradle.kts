plugins {
  `java-library`
  alias(libs.plugins.android.lint)
}

val javaVersion = JavaVersion.toVersion(libs.versions.java.get())

java {
  sourceCompatibility = javaVersion
  targetCompatibility = javaVersion
}
