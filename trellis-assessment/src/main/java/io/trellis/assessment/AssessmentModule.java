package io.trellis.assessment;

import io.trellis.assessment.domain.model.ItemSetDescription;
import io.trellis.assessment.domain.model.SubmittedItem;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.ValidationPipeline;
import java.util.List;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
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

  @Bean
  ValidationPipeline<ItemSetDescription> itemSetDetailsValidationPipeline(
      final List<CommandValidator<ItemSetDescription>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SubmittedItem> itemInputValidationPipeline(
      final List<CommandValidator<SubmittedItem>> validators) {
    return new ValidationPipeline<>(validators);
  }
}
