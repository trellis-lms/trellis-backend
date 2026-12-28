// The runnable backend: assembles the platform and business modules. Business modules are added as dependencies here.
plugins {
  id("trellis.spring-app")
}

dependencies {
  implementation(project(":trellis-common"))
  implementation(project(":trellis-platform"))
  // Business modules
  implementation(project(":trellis-assessment"))
  implementation(project(":trellis-classroom"))
  implementation(project(":trellis-identity"))
  implementation(project(":trellis-learning-content"))
  implementation(project(":trellis-notification"))
  // JPA maps the business aggregates (ADR 0004); PersistenceConfiguration points the scan at the modules.
  implementation(libs.spring.boot.starter.data.jpa)
  // OpenAPI document at /v3/api-docs (exported to contracts/openapi/openapi.json).
  implementation(libs.springdoc.openapi.webmvc.api)
  implementation(libs.spring.boot.starter.actuator)
  // Bounded, expiring cache of the maintenance gate's per-actor permission decision.
  implementation(libs.caffeine)

  // Tests of one live connection stand in for the session (ADR 0023).
  testImplementation(libs.spring.boot.starter.websocket)
  testImplementation(testFixtures(project(":trellis-common")))
  testImplementation(libs.spring.boot.testcontainers)
  testImplementation(libs.testcontainers.postgresql)
  testImplementation(libs.testcontainers.junit.jupiter)
  testImplementation(libs.archunit.junit5)
  // The SMTP delivery test drives the real sender.
  testImplementation("org.springframework.boot:spring-boot-starter-mail")
}

// API contracts (decision T12): ApiContractsExport boots the app (test profile, Testcontainers Postgres) and
// writes or checks contracts/openapi/openapi.json. The published
// npm and PyPI contract packages are generated from those committed files (docs/architecture/contracts.md).
val apiContractsTag = "api-contracts"

tasks.named<Test>("test") {
  useJUnitPlatform { excludeTags(apiContractsTag) }
  // PersonalDataErasureTest runs the operator scripts and reads the table map.
  inputs
    .dir(rootProject.file("build-logic/scripts/ops"))
    .withPathSensitivity(PathSensitivity.RELATIVE)
  inputs
    .file(rootProject.file("docs/guide/personal-data.md"))
    .withPathSensitivity(PathSensitivity.RELATIVE)
}

fun registerApiContractsTask(
  name: String,
  mode: String,
  text: String,
) = tasks.register<Test>(name) {
  group = "api contracts"
  description = text
  testClassesDirs = sourceSets["test"].output.classesDirs
  classpath = sourceSets["test"].runtimeClasspath
  useJUnitPlatform { includeTags(apiContractsTag) }
  systemProperty("trellis.api-contracts.mode", mode)
  systemProperty(
    "trellis.api-contracts.stale-dir",
    layout.buildDirectory
      .dir("api-contracts")
      .get()
      .asFile.absolutePath,
  )
  // Inputs are the whole application plus the committed files; always run rather than model them.
  outputs.upToDateWhen { false }
}

registerApiContractsTask(
  "exportApiContracts",
  "write",
  "Writes contracts/openapi/openapi.json from the running app.",
)
val checkApiContracts =
  registerApiContractsTask(
    "checkApiContracts",
    "check",
    "Fails when contracts/openapi/openapi.json is stale.",
  )

// The packages consumers install are generated from the committed file by scripts outside Gradle
// (uv, node and pnpm, pinned in mise.toml). Without this a stale one passes the build.
val checkContractPackages =
  tasks.register<Exec>("checkContractPackages") {
    group = "api contracts"
    description = "Fails when the committed contract packages differ from what contracts/ generates."
    workingDir = rootDir
    commandLine("build-logic/scripts/contracts/generate.sh", "--check")
    mustRunAfter(checkApiContracts)
  }

tasks.named("check") { dependsOn(checkApiContracts, checkContractPackages) }
