// Sample business module: the living example of every platform seam. Copy it when starting a real module
// (see README.md). Packages: api -> domain -> application -> infrastructure / web.
plugins {
  id("trellis.spring-module")
}

dependencies {
  implementation(project(":trellis-common"))
  implementation(project(":trellis-platform"))
  implementation(libs.spring.boot.starter.data.jpa)
  implementation(libs.swagger.annotations)
  implementation("io.micrometer:micrometer-observation")
  implementation("org.springframework:spring-tx")
}
