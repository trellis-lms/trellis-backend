package io.trellis.learningcontent.application.video.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.TranscriptOutcome;
import io.trellis.learningcontent.application.video.usecase.recording.RecordReadingResultCommand;
import io.trellis.learningcontent.domain.video.value.ReadingLine;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.Readings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.val;
import org.junit.jupiter.api.Test;

class RecordReadingResultValidatorTest {
  private final RecordReadingResultValidator validator = new RecordReadingResultValidator();

  @Test
  void readingsUpToTheTotalLimitAreAccepted() {
    // When
    val violations = validate(linesWithReadings(10_000));

    // Then
    assertTrue(violations.isEmpty());
  }

  @Test
  void readingsOverTheTotalLimitAreRefused() {
    // Given: one more character than 10 000 readings of 200.
    val lines = new ArrayList<>(linesWithReadings(9_999));
    lines.add(new ReadingLine(List.of(piece(RecordReadingResultValidator.MAX_READING), piece(1))));

    // When
    val violations = validate(lines);

    // Then
    assertEquals(1, violations.asList().size());
    assertEquals(VideoValidationCodes.TOO_LONG, violations.asList().getFirst().code());
  }

  private static List<ReadingLine> linesWithReadings(final int count) {
    return Collections.nCopies(
        count, new ReadingLine(List.of(piece(RecordReadingResultValidator.MAX_READING))));
  }

  private static ReadingPiece piece(final int readingLength) {
    return new ReadingPiece("字", new Readings("あ".repeat(readingLength), null, null), false);
  }

  private Violations validate(final List<ReadingLine> lines) {
    val violations = new Violations();
    validator.validate(
        null, new RecordReadingResultCommand(TranscriptOutcome.READY, null, 1, lines), violations);
    return violations;
  }
}
