package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.validation.ReviewTextLimits;
import io.trellis.learningcontent.application.video.usecase.practicing.RecordPracticeAnswerCommand;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import org.springframework.stereotype.Component;

/**
 * Rules of an answered exercise. Sizes are bounded and only a real answer (at least one non-blank
 * entry) is accepted: an exercise the learner skipped or only revealed is not recorded.
 */
@Component
public class RecordPracticeAnswerValidator
    implements CommandValidator<RecordPracticeAnswerCommand> {
  static final int MAX_ANSWERS = 20;
  static final int MAX_ANSWER_LENGTH = 1_000;
  static final int MAX_COUNT = 100;
  static final int MAX_SCORE = 100;

  @Override
  public void validate(
      final RequestContext ctx,
      final RecordPracticeAnswerCommand command,
      final Violations violations) {
    violations.check(
        YoutubeVideoId.isValid(command.videoId()),
        "videoId",
        VideoValidationCodes.INVALID,
        "videoId is invalid");
    violations.check(
        LanguageCode.isSupported(command.language()),
        "language",
        VideoValidationCodes.UNSUPPORTED,
        "language is not a supported language tag");
    violations.check(
        command.kind() != null, "kind", VideoValidationCodes.REQUIRED, "kind is required");
    validateSegment(command, violations);
    validateAnswers(command, violations);
    validateCounts(command, violations);
    validateSelfRating(command, violations);
    validateCardText(command, violations);
  }

  /**
   * A self-rated kind is graded by its rating, so it needs one; a typed kind must not claim one.
   */
  private static void validateSelfRating(
      final RecordPracticeAnswerCommand command, final Violations violations) {
    if (command.kind() == null) {
      return;
    }
    final boolean selfRated = command.kind().isSelfRated();
    violations.check(
        !selfRated || command.selfRating() != null,
        "selfRating",
        VideoValidationCodes.REQUIRED,
        "selfRating is required for a self-rated exercise");
    violations.check(
        selfRated || command.selfRating() == null,
        "selfRating",
        VideoValidationCodes.NOT_ALLOWED,
        "selfRating is only for a self-rated exercise");
  }

  private static void validateCardText(
      final RecordPracticeAnswerCommand command, final Violations violations) {
    violations.check(
        command.videoTitle() == null
            || command.videoTitle().length() <= ReviewTextLimits.VIDEO_TITLE,
        "videoTitle",
        VideoValidationCodes.TOO_LONG,
        "videoTitle is too long");
    violations.check(
        command.translation() == null || command.translation().length() <= ReviewTextLimits.MEANING,
        "translation",
        VideoValidationCodes.TOO_LONG,
        "translation is too long");
  }

  private static void validateSegment(
      final RecordPracticeAnswerCommand command, final Violations violations) {
    final Long start = command.segmentStartMs();
    final Long end = command.segmentEndMs();
    violations.check(
        start != null
            && end != null
            && start >= 0
            && end > start
            && end <= VideoLimits.MAX_TIMELINE_MS,
        "segmentStartMs",
        VideoValidationCodes.OUT_OF_RANGE,
        "the segment must be a non-empty range on the video timeline");
    final String sentence = command.sentence();
    violations.check(
        sentence != null && !sentence.isBlank(),
        "sentence",
        VideoValidationCodes.REQUIRED,
        "sentence is required");
    violations.check(
        sentence == null || sentence.length() <= RecordTranscriptResultValidator.MAX_SEGMENT_TEXT,
        "sentence",
        VideoValidationCodes.TOO_LONG,
        "sentence is too long");
  }

  private static void validateAnswers(
      final RecordPracticeAnswerCommand command, final Violations violations) {
    violations.check(
        command.answers().size() <= MAX_ANSWERS,
        "answers",
        VideoValidationCodes.TOO_MANY,
        "too many answers");
    violations.check(
        command.answers().stream().allMatch(a -> a != null && a.length() <= MAX_ANSWER_LENGTH),
        "answers",
        VideoValidationCodes.TOO_LONG,
        "an answer is too long");
    violations.check(
        command.answers().stream().anyMatch(a -> a != null && !a.isBlank()),
        "answers",
        VideoValidationCodes.UNANSWERED,
        "only answered exercises are recorded");
  }

  private static void validateCounts(
      final RecordPracticeAnswerCommand command, final Violations violations) {
    final Integer correct = command.correctCount();
    final Integer total = command.totalCount();
    violations.check(
        correct != null && total != null && correct >= 0 && correct <= total && total <= MAX_COUNT,
        "correctCount",
        VideoValidationCodes.OUT_OF_RANGE,
        "correctCount must be between 0 and totalCount");
    final Integer score = command.score();
    violations.check(
        score != null && score >= 0 && score <= MAX_SCORE,
        "score",
        VideoValidationCodes.OUT_OF_RANGE,
        "score must be between 0 and 100");
  }
}
