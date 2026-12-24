package io.trellis.learningcontent.application.video.usecase.recording;

import io.trellis.learningcontent.api.dto.ReadingFailureCode;
import io.trellis.learningcontent.api.dto.TranscriptOutcome;
import io.trellis.learningcontent.domain.video.value.ReadingLine;
import java.util.List;

/**
 * The worker's answer to a readings request.
 *
 * @param failureCode required when {@code outcome} is {@code FAILED}
 * @param engineVersion required when {@code outcome} is {@code READY}
 * @param lines required when {@code outcome} is {@code READY}: one per transcript segment
 */
public record RecordReadingResultCommand(
    TranscriptOutcome outcome,
    ReadingFailureCode failureCode,
    Integer engineVersion,
    List<ReadingLine> lines) {
  public RecordReadingResultCommand {
    lines = lines == null ? List.of() : List.copyOf(lines);
  }
}
