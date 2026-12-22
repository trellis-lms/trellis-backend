package io.trellis.assessment;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * Registers the module: adding the Gradle dependency to {@code trellis-app} is all the application
 * needs. Scans only the sub-packages, so this class is not picked up a second time.
 */
@AutoConfiguration
@ComponentScan(
    basePackages = {
      "io.trellis.assessment.application",
      "io.trellis.assessment.infrastructure",
      "io.trellis.assessment.web"
    })
public class AssessmentModule {
  public static final String NAME = "assessment";
}
