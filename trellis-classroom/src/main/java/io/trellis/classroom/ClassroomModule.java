package io.trellis.classroom;

import io.trellis.classroom.application.classpost.validation.NewPosts;
import io.trellis.classroom.application.classpost.validation.PostDetails;
import io.trellis.classroom.application.teachingclass.validation.ClassDetails;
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
      "io.trellis.classroom.application",
      "io.trellis.classroom.infrastructure",
      "io.trellis.classroom.web"
    })
public class ClassroomModule {
  public static final String NAME = "classroom";

  @Bean
  ValidationPipeline<ClassDetails> classValidationPipeline(
      final List<CommandValidator<ClassDetails>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<NewPosts> newPostsValidationPipeline(
      final List<CommandValidator<NewPosts>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<PostDetails> postValidationPipeline(
      final List<CommandValidator<PostDetails>> validators) {
    return new ValidationPipeline<>(validators);
  }
}
