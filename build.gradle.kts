import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.Lint
import dev.detekt.gradle.extensions.DetektExtension

plugins {
  alias(libs.plugins.android.library) apply false
  alias(libs.plugins.android.lint) apply false
  alias(libs.plugins.kotlin.jvm) apply false
  alias(libs.plugins.detekt) apply false
}

fun Lint.configureSharedLint() {
  abortOnError = true
  warningsAsErrors = true
  checkDependencies = true
  checkTestSources = true
  disable += setOf("GradleDependency", "AndroidGradlePluginVersion")
}

val detektPlugin = libs.plugins.detekt.get().pluginId
val detektKtlintWrapper = libs.detekt.rules.ktlint.wrapper

subprojects {
  group = "com.betterhv.eink"
  version = "0.1.0"

  pluginManager.withPlugin("com.android.library") {
    extensions.configure<LibraryExtension> {
      lint { configureSharedLint() }
    }
  }
  pluginManager.withPlugin("com.android.lint") {
    extensions.configure<Lint> { configureSharedLint() }
  }

  pluginManager.apply(detektPlugin)
  dependencies.add("detektPlugins", detektKtlintWrapper)
  extensions.configure<DetektExtension> {
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    buildUponDefaultConfig = false
    ignoreFailures = false
  }
}
