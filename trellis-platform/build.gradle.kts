// Spring infrastructure, persistence, security, observability, AOP, events and the HTTP edge.
plugins {
  id("trellis.spring-module")
}

dependencies {
  api(project(":trellis-common"))
  api(libs.spring.boot.starter.data.jpa)
  api(libs.spring.boot.starter.liquibase)
  api(libs.spring.boot.starter.actuator)
  api(libs.spring.boot.starter.opentelemetry)
  api(libs.spring.boot.starter.aspectj)
  api(libs.spring.boot.starter.kafka)
  api(libs.spring.boot.starter.webmvc)
  api(libs.spring.boot.starter.validation)
  api(libs.spring.boot.starter.security.oauth2.resource.server)
  // Authorization and actor resolution share these JWT decoding APIs with the HTTP edge.
  api("org.springframework.security:spring-security-core")
  api("org.springframework.security:spring-security-oauth2-jose")
  api("org.springframework.security:spring-security-oauth2-resource-server")
  implementation("io.micrometer:micrometer-core")
  implementation(libs.micrometer.registry.prometheus)
  implementation("io.micrometer:context-propagation")
  implementation("tools.jackson.core:jackson-databind")
  implementation(libs.caffeine)
  implementation(libs.bucket4j.core)
  // Redis-backed buckets are optional: only active when trellis.rate-limit.store=redis.
  implementation(libs.bucket4j.lettuce)
  implementation(libs.lettuce.core)
  implementation("org.springframework:spring-tx")
  // Compile-time access only for PostgresChannelListener: LISTEN has no JDBC-standard API.
  implementation(libs.postgresql)

  // The serialized envelope must conform to the published event schema.
  testImplementation(libs.json.schema.validator)
}
