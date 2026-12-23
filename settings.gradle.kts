// Root of the Trellis backend build (decision T21: the backend is its own repo; the web and Python
// repos consume the published contract packages instead of sharing this build).
pluginManagement {
  includeBuild("build-logic/conventions")
  repositories {
    gradlePluginPortal()
    mavenCentral()
  }
}

plugins {
  id("com.diffplug.spotless") version "8.11.0" apply false
}

dependencyResolutionManagement {
  repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
  repositories {
    mavenCentral()
  }
}

rootProject.name = "trellis"

// One flat directory per module at the repo root, named exactly after the Gradle project
// (decision T25): :trellis-platform lives in trellis-platform/.
val modules =
  listOf(
    "trellis-common",
    "trellis-platform",
    "trellis-notification",
    "trellis-identity",
    "trellis-learning-content",
    "trellis-assessment",
    "trellis-classroom",
    "trellis-app",
  )

modules.forEach { name ->
  include(name)
  project(":$name").projectDir = file(name)
}
