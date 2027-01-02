package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.PracticeExerciseKind;
import io.trellis.learningcontent.application.review.validation.ReviewTextLimits;
import io.trellis.learningcontent.application.video.usecase.practicing.RecordPracticeAnswerCommand;
import io.trellis.learningcontent.domain.video.policy.PracticeBlankRules;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import io.trellis.learningcontent.domain.video.value.YoutubeVideoId;
import org.springframework.stereotype.Component;

/**
 * Rules of an answered exercise, before its sentence is read. Sizes are bounded and only a real
 * answer is accepted.
 */
@Component
public class RecordPracticeAnswerValidator
    implements CommandValidator<RecordPracticeAnswerCommand> {
  static final int MAX_TYPED_LENGTH = 1_000;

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
        LanguageCode.isKept(command.language()),
        "language",
        VideoValidationCodes.UNSUPPORTED,
        "language is not a supported language tag");
    violations.check(
        command.kind() != null, "kind", VideoValidationCodes.REQUIRED, "kind is required");
    validateSegment(command, violations);
    validateAnswer(command, violations);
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
    // The server's own text is practised wherever it holds one; only a browser line sends its text.
    final String sentence = command.sentence();
    violations.check(
        command.namesHeldSentence() || (sentence != null && !sentence.isBlank()),
        "sentence",
        VideoValidationCodes.REQUIRED,
        "sentence is required for a line the server does not hold");
    violations.check(
        sentence == null || sentence.length() <= RecordTranscriptResultValidator.MAX_SEGMENT_TEXT,
        "sentence",
        VideoValidationCodes.TOO_LONG,
        "sentence is too long");
  }

  /**
   * Only a real answer is recorded: an exercise the learner skipped or only revealed is not. Where
   * the blanks lie is checked once the sentence is known.
   */
  private static void validateAnswer(
      final RecordPracticeAnswerCommand command, final Violations violations) {
    if (command.kind() == PracticeExerciseKind.DICTATION) {
      violations.check(
          command.typed() != null && !command.typed().isBlank(),
          "typed",
          VideoValidationCodes.UNANSWERED,
          "only answered exercises are recorded");
      violations.check(
          command.typed() == null || command.typed().length() <= MAX_TYPED_LENGTH,
          "typed",
          VideoValidationCodes.TOO_LONG,
          "typed is too long");
    } else {
      violations.check(
          command.typed() == null,
          "typed",
          VideoValidationCodes.NOT_ALLOWED,
          "typed is for a dictation");
    }
    if (command.kind() == PracticeExerciseKind.FILL_BLANK) {
      violations.check(
          PracticeBlankRules.isAnswered(command.blanks()),
          "blanks",
          VideoValidationCodes.UNANSWERED,
          "only answered exercises are recorded");
    } else {
      violations.check(
          command.blanks().isEmpty(),
          "blanks",
          VideoValidationCodes.NOT_ALLOWED,
          "blanks are for a fill-in");
    }
  }
}
