package io.trellis.assessment;

import io.trellis.assessment.application.bank.validation.BankDetails;
import io.trellis.assessment.application.reviewgame.usecase.recording.SaveReviewGameRunCommand;
import io.trellis.assessment.application.round.validation.RoundCandidate;
import io.trellis.assessment.application.selfstudy.validation.MockAnswersCommand;
import io.trellis.assessment.application.selfstudy.validation.PracticeRunCommand;
import io.trellis.assessment.application.selfstudy.validation.PracticeSetContent;
import io.trellis.assessment.application.selfstudy.validation.StartMockExamCommand;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.questionset.model.ExamContent;
import io.trellis.assessment.domain.reviewgame.model.ReviewGameReply;
import io.trellis.assessment.domain.selfstudy.model.PracticeReply;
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
  public static final String NAME = "assessment";

  @Bean
  ValidationPipeline<ExamContent> examValidationPipeline(
      final List<CommandValidator<ExamContent>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<BankDetails> bankValidationPipeline(
      final List<CommandValidator<BankDetails>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<RoundCandidate> roundValidationPipeline(
      final List<CommandValidator<RoundCandidate>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<PracticeSetContent> practiceSetValidationPipeline(
      final List<CommandValidator<PracticeSetContent>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<PracticeRunCommand> practiceRunValidationPipeline(
      final List<CommandValidator<PracticeRunCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<PracticeReply> practiceReplyValidationPipeline(
      final List<CommandValidator<PracticeReply>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<StartMockExamCommand> mockExamStartValidationPipeline(
      final List<CommandValidator<StartMockExamCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<MockAnswersCommand> mockAnswersValidationPipeline(
      final List<CommandValidator<MockAnswersCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<QuestionBody> questionValidationPipeline(
      final List<CommandValidator<QuestionBody>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SaveReviewGameRunCommand> reviewGameRunValidationPipeline(
      final List<CommandValidator<SaveReviewGameRunCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<ReviewGameReply> reviewGameReplyValidationPipeline(
      final List<CommandValidator<ReviewGameReply>> validators) {
    return new ValidationPipeline<>(validators);
  }
}
