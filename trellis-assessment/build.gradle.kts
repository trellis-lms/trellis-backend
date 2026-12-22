// Business module assessment (ADR 0015): question sets, attempts and grading. Depends only on common and platform;
// trellis-learning-content may depend on its api/ package, never the reverse.
plugins {
  id("trellis.spring-module")
}

dependencies {
  implementation(project(":trellis-common"))
  implementation(project(":trellis-platform"))
}
