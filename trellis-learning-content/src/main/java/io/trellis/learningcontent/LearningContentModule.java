package io.trellis.learningcontent;

import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.identity.api.security.ServiceOnlyPermissions;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.learningcontent.api.security.CourseRoles;
import io.trellis.learningcontent.api.security.TranslationProviderPermissions;
import io.trellis.learningcontent.application.review.usecase.managing.ApplyCardActionCommand;
import io.trellis.learningcontent.application.review.usecase.managing.SetCardTopicCommand;
import io.trellis.learningcontent.application.review.usecase.managing.UpdateReviewCardCommand;
import io.trellis.learningcontent.application.review.usecase.saving.SaveSentenceCommand;
import io.trellis.learningcontent.application.review.usecase.saving.SaveWordCommand;
import io.trellis.learningcontent.application.review.usecase.settings.UpdateReviewSettingsCommand;
import io.trellis.learningcontent.application.review.usecase.sorting.RecordWordTopicCommand;
import io.trellis.learningcontent.application.review.usecase.studying.AnswerReviewCardCommand;
import io.trellis.learningcontent.application.review.usecase.studying.CheckReviewCardAnswerCommand;
import io.trellis.learningcontent.application.video.usecase.captionsource.ReportCaptionStatusCommand;
import io.trellis.learningcontent.application.video.usecase.captionsource.ReserveCaptionCallCommand;
import io.trellis.learningcontent.application.video.usecase.captionsource.SaveCaptionPolicyCommand;
import io.trellis.learningcontent.application.video.usecase.captionsource.SaveProviderKeyCommand;
import io.trellis.learningcontent.application.video.usecase.captionsource.SettleCaptionCallCommand;
import io.trellis.learningcontent.application.video.usecase.history.PracticeHistoryRequest;
import io.trellis.learningcontent.application.video.usecase.identifying.UpdateVideoLearnerSettingsCommand;
import io.trellis.learningcontent.application.video.usecase.library.ImportVideoLibraryCommand;
import io.trellis.learningcontent.application.video.usecase.library.OpenLibraryVideoCommand;
import io.trellis.learningcontent.application.video.usecase.library.RecordVideoPositionCommand;
import io.trellis.learningcontent.application.video.usecase.noting.VideoNoteCommand;
import io.trellis.learningcontent.application.video.usecase.practicing.RecordPracticeAnswerCommand;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.SetVideoVisibilityCommand;
import io.trellis.learningcontent.application.video.usecase.recording.RecordReadingResultCommand;
import io.trellis.learningcontent.application.video.usecase.recording.RecordTranscriptResultCommand;
import io.trellis.learningcontent.application.video.usecase.recording.RecordTranslationResultCommand;
import io.trellis.learningcontent.application.video.usecase.requesting.RequestVideoTranscriptCommand;
import io.trellis.learningcontent.application.video.usecase.translating.RequestServerTranslationCommand;
import io.trellis.learningcontent.application.video.usecase.translating.SaveTranscriptTranslationCommand;
import io.trellis.learningcontent.application.video.usecase.translationprovider.PreviewTranslationCommand;
import io.trellis.learningcontent.application.video.usecase.translationprovider.SaveTranslationKeyCommand;
import io.trellis.learningcontent.application.video.usecase.translationprovider.SaveTranslationProvidersCommand;
import io.trellis.learningcontent.application.video.usecase.translationprovider.TestTranslationProviderCommand;
import io.trellis.learningcontent.application.wordmeaning.usecase.LookUpWordMeaningCommand;
import io.trellis.learningcontent.domain.course.model.CourseDetails;
import io.trellis.platform.security.authz.ResourceRelationship;
import io.trellis.platform.security.authz.ResourceRoleRelationship;
import java.util.List;
import java.util.Set;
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
      "io.trellis.learningcontent.application",
      "io.trellis.learningcontent.infrastructure",
      "io.trellis.learningcontent.web"
    })
public class LearningContentModule {
  public static final String NAME = "learning-content";

  /** Tells identity that holding {@code course-owner} at a course means owning it. */
  @Bean
  ResourceRoleRelationship courseOwnerRelationship() {
    return new ResourceRoleRelationship(CourseRoles.OWNER, ResourceRelationship.OWNER);
  }

  /** Only the workers may read the saved provider keys back. */
  @Bean
  ServiceOnlyPermissions captionKeyReaders() {
    return () ->
        Set.of(CaptionSourcePermissions.READ_KEYS, TranslationProviderPermissions.READ_KEYS);
  }

  @Bean
  ValidationPipeline<CourseDetails> courseValidationPipeline(
      final List<CommandValidator<CourseDetails>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SetVideoVisibilityCommand> setVideoVisibilityValidationPipeline(
      final List<CommandValidator<SetVideoVisibilityCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<RequestVideoTranscriptCommand> requestVideoTranscriptValidationPipeline(
      final List<CommandValidator<RequestVideoTranscriptCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<RecordTranscriptResultCommand> recordTranscriptResultValidationPipeline(
      final List<CommandValidator<RecordTranscriptResultCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SaveTranscriptTranslationCommand> saveTranscriptTranslationValidationPipeline(
      final List<CommandValidator<SaveTranscriptTranslationCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<RequestServerTranslationCommand> requestServerTranslationValidationPipeline(
      final List<CommandValidator<RequestServerTranslationCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<RecordTranslationResultCommand> recordTranslationResultValidationPipeline(
      final List<CommandValidator<RecordTranslationResultCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<RecordReadingResultCommand> recordReadingResultValidationPipeline(
      final List<CommandValidator<RecordReadingResultCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<RecordPracticeAnswerCommand> recordPracticeAnswerValidationPipeline(
      final List<CommandValidator<RecordPracticeAnswerCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<UpdateVideoLearnerSettingsCommand>
      updateVideoLearnerSettingsValidationPipeline(
          final List<CommandValidator<UpdateVideoLearnerSettingsCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<OpenLibraryVideoCommand> openLibraryVideoValidationPipeline(
      final List<CommandValidator<OpenLibraryVideoCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<RecordVideoPositionCommand> recordVideoPositionValidationPipeline(
      final List<CommandValidator<RecordVideoPositionCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<ImportVideoLibraryCommand> importVideoLibraryValidationPipeline(
      final List<CommandValidator<ImportVideoLibraryCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<PracticeHistoryRequest> practiceHistoryValidationPipeline(
      final List<CommandValidator<PracticeHistoryRequest>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SaveCaptionPolicyCommand> saveCaptionPolicyValidationPipeline(
      final List<CommandValidator<SaveCaptionPolicyCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<ReportCaptionStatusCommand> reportCaptionStatusValidationPipeline(
      final List<CommandValidator<ReportCaptionStatusCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SaveProviderKeyCommand> saveProviderKeyValidationPipeline(
      final List<CommandValidator<SaveProviderKeyCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SaveTranslationProvidersCommand> saveTranslationProvidersValidationPipeline(
      final List<CommandValidator<SaveTranslationProvidersCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SaveTranslationKeyCommand> saveTranslationKeyValidationPipeline(
      final List<CommandValidator<SaveTranslationKeyCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<PreviewTranslationCommand> previewTranslationValidationPipeline(
      final List<CommandValidator<PreviewTranslationCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<LookUpWordMeaningCommand> lookUpWordMeaningValidationPipeline(
      final List<CommandValidator<LookUpWordMeaningCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<TestTranslationProviderCommand> testTranslationProviderValidationPipeline(
      final List<CommandValidator<TestTranslationProviderCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<ReserveCaptionCallCommand> reserveCaptionCallValidationPipeline(
      final List<CommandValidator<ReserveCaptionCallCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SettleCaptionCallCommand> settleCaptionCallValidationPipeline(
      final List<CommandValidator<SettleCaptionCallCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<VideoNoteCommand> videoNoteValidationPipeline(
      final List<CommandValidator<VideoNoteCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<CheckReviewCardAnswerCommand> checkReviewCardAnswerValidationPipeline(
      final List<CommandValidator<CheckReviewCardAnswerCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<AnswerReviewCardCommand> answerReviewCardValidationPipeline(
      final List<CommandValidator<AnswerReviewCardCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<UpdateReviewSettingsCommand> updateReviewSettingsValidationPipeline(
      final List<CommandValidator<UpdateReviewSettingsCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SaveWordCommand> saveWordValidationPipeline(
      final List<CommandValidator<SaveWordCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SaveSentenceCommand> saveSentenceValidationPipeline(
      final List<CommandValidator<SaveSentenceCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<UpdateReviewCardCommand> updateReviewCardValidationPipeline(
      final List<CommandValidator<UpdateReviewCardCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<ApplyCardActionCommand> applyCardActionValidationPipeline(
      final List<CommandValidator<ApplyCardActionCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<SetCardTopicCommand> setCardTopicValidationPipeline(
      final List<CommandValidator<SetCardTopicCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }

  @Bean
  ValidationPipeline<RecordWordTopicCommand> recordWordTopicValidationPipeline(
      final List<CommandValidator<RecordWordTopicCommand>> validators) {
    return new ValidationPipeline<>(validators);
  }
}
