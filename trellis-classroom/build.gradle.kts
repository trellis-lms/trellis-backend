// Business module classroom (ADR 0020): classes, invite codes and rosters. Depends on the identity api
// (account names) and the notification api (the inbox event); other modules read rosters through its api/.
plugins {
  id("trellis.spring-module")
}

dependencies {
  implementation(project(":trellis-common"))
  implementation(project(":trellis-identity"))
  implementation(project(":trellis-notification"))
  implementation(project(":trellis-platform"))
  implementation(libs.spring.boot.starter.data.jpa)
  implementation("io.micrometer:micrometer-observation")
  implementation("org.springframework:spring-tx")
}
