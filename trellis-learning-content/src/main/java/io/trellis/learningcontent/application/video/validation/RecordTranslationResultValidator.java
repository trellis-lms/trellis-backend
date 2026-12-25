package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.TranscriptOutcome;
import io.trellis.learningcontent.application.video.usecase.recording.RecordTranslationResultCommand;
import io.trellis.learningcontent.domain.video.value.TranscriptSegment;
import io.trellis.learningcontent.domain.video.value.TranscriptWord;
import io.trellis.learningcontent.domain.videolesson.policy.LessonContentRules;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Rules of the worker's translation answer: what it stores is served to every learner of the video,
 * so it gets the same bounds as a transcript result, and its words the bounds of a lesson word. The
 * timeline and line index checks need the transcript and are the use case's.
 */
@Component
public class RecordTranslationResultValidator
    implements CommandValidator<RecordTranslationResultCommand> {
  // The worker asks for 6 words per 40 lines, so the longest transcript gives about 1,500.
  static final int MAX_WORDS = 2_000;
  static final String FIELD_WORDS = "words";
  static final String FIELD_OUTCOME = "outcome";
  static final String FIELD_FAILURE_CODE = "failureCode";
  static final String FIELD_SEGMENTS = "segments";

  @Override
  public void validate(
      final RequestContext ctx,
      final RecordTranslationResultCommand command,
      final Violations violations) {
    violations.check(
        command.outcome() != null,
        FIELD_OUTCOME,
        VideoValidationCodes.REQUIRED,
        "outcome is required");
    if (command.outcome() == TranscriptOutcome.FAILED) {
      violations.check(
          command.failureCode() != null,
          FIELD_FAILURE_CODE,
          VideoValidationCodes.REQUIRED,
          "failureCode is required for a failed translation");
      violations.check(
          command.segments().isEmpty(),
          FIELD_SEGMENTS,
          VideoValidationCodes.NOT_ALLOWED,
          "a failed translation has no segments");
      violations.check(
          command.words().isEmpty(),
          FIELD_WORDS,
          VideoValidationCodes.NOT_ALLOWED,
          "a failed translation has no words");
      return;
    }
    violations.check(
        command.failureCode() == null,
        FIELD_FAILURE_CODE,
        VideoValidationCodes.NOT_ALLOWED,
        "failureCode is only for a failed translation");
    violations.check(
        !command.segments().isEmpty(),
        FIELD_SEGMENTS,
        VideoValidationCodes.REQUIRED,
        "segments must not be empty");
    violations.check(
        command.segments().size() <= RecordTranscriptResultValidator.MAX_SEGMENTS,
        FIELD_SEGMENTS,
        VideoValidationCodes.TOO_MANY,
        "too many segments");
    long total = 0;
    boolean segmentTooLong = false;
    for (final TranscriptSegment segment : command.segments()) {
      final int length = segment.text() == null ? 0 : segment.text().length();
      segmentTooLong |= length > RecordTranscriptResultValidator.MAX_SEGMENT_TEXT;
      total += length;
    }
    violations.check(
        !segmentTooLong,
        FIELD_SEGMENTS,
        VideoValidationCodes.TOO_LONG,
        "a segment's text is too long");
    violations.check(
        total <= RecordTranscriptResultValidator.MAX_TOTAL_TEXT,
        FIELD_SEGMENTS,
        VideoValidationCodes.TOO_LONG,
        "the translation is too long");
    validateWords(command.words(), violations);
  }

  private static void validateWords(final List<TranscriptWord> words, final Violations violations) {
    if (words.size() > MAX_WORDS) {
      violations.add(FIELD_WORDS, VideoValidationCodes.TOO_MANY, "too many words");
      return;
    }
    for (int index = 0; index < words.size(); index++) {
      if (violations.asList().size() >= RecordTranscriptResultValidator.MAX_REPORTED) {
        return;
      }
      final String at = FIELD_WORDS + "[" + index + "]";
      violations.check(
          isText(words.get(index).word(), LessonContentRules.MAX_WORD),
          at + ".word",
          VideoValidationCodes.INVALID,
          "a word must be 1 to " + LessonContentRules.MAX_WORD + " characters");
      violations.check(
          isText(words.get(index).meaning(), LessonContentRules.MAX_MEANING),
          at + ".meaning",
          VideoValidationCodes.INVALID,
          "a meaning must be 1 to " + LessonContentRules.MAX_MEANING + " characters");
    }
  }

  // The database refuses NUL and half a surrogate pair, which would lose the whole answer.
  private static boolean isText(final String value, final int max) {
    final String stripped = value.strip();
    return !stripped.isEmpty()
        && stripped.length() <= max
        && stripped
            .codePoints()
            .noneMatch(
                point ->
                    point == 0
                        || point >= Character.MIN_SURROGATE && point <= Character.MAX_SURROGATE);
  }
}
