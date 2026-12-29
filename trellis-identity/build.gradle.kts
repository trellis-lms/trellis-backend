// Native account lifecycle and external identity integration. Passwords and raw tokens never leave this module.
plugins {
  id("trellis.spring-module")
}

dependencies {
  implementation(project(":trellis-common"))
  implementation(project(":trellis-platform"))
  implementation(libs.spring.boot.starter.data.jpa)
  implementation(libs.swagger.annotations)
  implementation("org.springframework.boot:spring-boot-starter-mail")
  // Its SMTP exceptions tell a refused sender from a refused connection.
  implementation("org.eclipse.angus:angus-mail")
  implementation("io.micrometer:micrometer-observation")
  implementation("org.springframework:spring-tx")
  // Google sign-in: the authorization code exchange and ID token verification (ADR 0025).
  implementation("org.springframework.security:spring-security-oauth2-client")
  implementation("org.springframework.security:spring-security-oauth2-jose")
}
