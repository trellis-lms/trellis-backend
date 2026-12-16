// Business module assessment (ADR 0015): item sets, attempts and grading. Depends only on common and platform;
// trellis-learning-content may depend on its api/ package, never the reverse.
plugins {
  id("trellis.spring-module")
}

dependencies {
  implementation(project(":trellis-common"))
  implementation(project(":trellis-platform"))
  implementation(libs.spring.boot.starter.data.jpa)
  // Item content and answer keys are stored as JSONB documents (ADR 0004: JSON goes in through CAST).
  implementation("tools.jackson.core:jackson-databind")
  implementation("io.micrometer:micrometer-observation")
  implementation("org.springframework:spring-tx")
}
