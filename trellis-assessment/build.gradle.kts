// Business module assessment (ADR 0015): question sets, exam rounds, attempts and grading. Depends on common,
// platform, the classroom api (rosters), the identity api (account names) and the notification api (the inbox
// event); trellis-learning-content may depend on its api/ package, never the reverse.
plugins {
  id("trellis.spring-module")
}

dependencies {
  implementation(project(":trellis-classroom"))
  implementation(project(":trellis-common"))
  implementation(project(":trellis-identity"))
  implementation(project(":trellis-notification"))
  implementation(project(":trellis-platform"))
  implementation(libs.spring.boot.starter.data.jpa)
  // Live challenges (ADR 0023).
  implementation(libs.spring.boot.starter.websocket)
  // Question content and answer keys are JSONB documents.
  implementation("tools.jackson.core:jackson-databind")
  implementation("io.micrometer:micrometer-observation")
  implementation("org.springframework:spring-tx")
}
