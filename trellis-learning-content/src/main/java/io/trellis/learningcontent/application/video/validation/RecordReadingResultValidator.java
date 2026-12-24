package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.TranscriptOutcome;
import io.trellis.learningcontent.application.video.usecase.recording.RecordReadingResultCommand;
import io.trellis.learningcontent.domain.video.value.ReadingLine;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.Readings;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * Rules of the worker's readings answer that need no transcript. The result is stored as JSONB and
 * served to every learner, so its size and characters are bounded here; whether it fits the
 * captions is {@code ReadingLinesCheck}'s.
 */
@Component
public class RecordReadingResultValidator implements CommandValidator<RecordReadingResultCommand> {
  static final int MAX_READING = 200;
  static final long MAX_TOTAL_READINGS = 2_000_000;
  static final String FIELD_OUTCOME = "outcome";
  static final String FIELD_FAILURE_CODE = "failureCode";
  static final String FIELD_ENGINE_VERSION = "engineVersion";
  static final String FIELD_LINES = "lines";

  @Override
  public void validate(
      final RequestContext ctx,
      final RecordReadingResultCommand command,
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
          "failureCode is required for failed readings");
      violations.check(
          command.lines().isEmpty(),
          FIELD_LINES,
          VideoValidationCodes.NOT_ALLOWED,
          "failed readings have no lines");
      violations.check(
          command.engineVersion() == null,
          FIELD_ENGINE_VERSION,
          VideoValidationCodes.NOT_ALLOWED,
          "failed readings have no engineVersion");
      return;
    }
    validateReady(command, violations);
  }

  private static void validateReady(
      final RecordReadingResultCommand command, final Violations violations) {
    violations.check(
        command.failureCode() == null,
        FIELD_FAILURE_CODE,
        VideoValidationCodes.NOT_ALLOWED,
        "failureCode is only for failed readings");
    violations.check(
        command.engineVersion() != null && command.engineVersion() > 0,
        FIELD_ENGINE_VERSION,
        VideoValidationCodes.REQUIRED,
        "engineVersion must be a positive number");
    violations.check(
        !command.lines().isEmpty(),
        FIELD_LINES,
        VideoValidationCodes.REQUIRED,
        "lines must not be empty");
    if (command.lines().size() > RecordTranscriptResultValidator.MAX_SEGMENTS) {
      violations.add(FIELD_LINES, VideoValidationCodes.TOO_MANY, "too many lines");
      return;
    }
    validateLines(command, violations);
  }

  private static void validateLines(
      final RecordReadingResultCommand command, final Violations violations) {
    long totalText = 0;
    long totalReadings = 0;
    for (int index = 0; index < command.lines().size(); index++) {
      final ReadingLine line = command.lines().get(index);
      for (final ReadingPiece piece : line.pieces()) {
        totalText += piece.text().length();
        totalReadings += values(piece.readings()).mapToInt(String::length).sum();
      }
      if (violations.asList().size() >= RecordTranscriptResultValidator.MAX_REPORTED) {
        continue;
      }
      validateLine(line, FIELD_LINES + "[" + index + "]", violations);
    }
    violations.check(
        totalText <= RecordTranscriptResultValidator.MAX_TOTAL_TEXT
            && totalReadings <= MAX_TOTAL_READINGS,
        FIELD_LINES,
        VideoValidationCodes.TOO_LONG,
        "the readings are too long");
  }

  private static void validateLine(
      final ReadingLine line, final String at, final Violations violations) {
    violations.check(
        !line.pieces().isEmpty()
            && line.pieces().stream().allMatch(piece -> isWholeText(piece.text())),
        at,
        VideoValidationCodes.INVALID,
        "a line needs pieces, none empty or cutting a character in two");
    violations.check(
        line.pieces().stream()
            .flatMap(piece -> values(piece.readings()))
            .allMatch(RecordReadingResultValidator::isReading),
        at,
        VideoValidationCodes.INVALID,
        "a reading must be 1 to " + MAX_READING + " characters, not blank, without controls");
    violations.check(
        line.pieces().stream().allMatch(piece -> !piece.uncertain() || piece.readings() != null),
        at,
        VideoValidationCodes.NOT_ALLOWED,
        "uncertain is only for a piece with readings");
  }

  private static Stream<String> values(final Readings readings) {
    return readings == null
        ? Stream.empty()
        : Stream.of(readings.kana(), readings.pinyin(), readings.zhuyin())
            .filter(value -> value != null);
  }

  private static boolean isReading(final String value) {
    return !value.isBlank()
        && value.length() <= MAX_READING
        && isWholeText(value)
        && value.chars().noneMatch(Character::isISOControl);
  }

  // Half a surrogate pair is not text: the database refuses it.
  private static boolean isWholeText(final String value) {
    return !value.isEmpty()
        && value
            .codePoints()
            .noneMatch(
                point -> point >= Character.MIN_SURROGATE && point <= Character.MAX_SURROGATE);
  }
}
