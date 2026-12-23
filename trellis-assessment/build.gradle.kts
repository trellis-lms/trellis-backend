// Business module assessment (ADR 0015): question sets, attempts and grading. Depends only on common and platform;
// trellis-learning-content may depend on its api/ package, never the reverse.
plugins {
  id("trellis.spring-module")
}

dependencies {
  implementation(project(":trellis-common"))
  implementation(project(":trellis-platform"))
  implementation(libs.spring.boot.starter.data.jpa)
  // Question content and answer keys are JSONB documents.
  implementation("tools.jackson.core:jackson-databind")
  implementation("io.micrometer:micrometer-observation")
  implementation("org.springframework:spring-tx")
}
