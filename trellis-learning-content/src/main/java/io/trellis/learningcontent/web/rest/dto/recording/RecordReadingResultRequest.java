package io.trellis.learningcontent.web.rest.dto.recording;

import io.trellis.learningcontent.api.dto.ReadingFailureCode;
import io.trellis.learningcontent.api.dto.TranscriptOutcome;
import io.trellis.learningcontent.application.video.usecase.recording.RecordReadingResultCommand;
import io.trellis.learningcontent.domain.video.value.ReadingLine;
import io.trellis.learningcontent.domain.video.value.ReadingPiece;
import io.trellis.learningcontent.domain.video.value.Readings;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Body of the worker's readings answer. Bean Validation checks shape only; which fields an outcome
 * needs, every limit and the fit with the transcript belong to the application layer.
 */
public record RecordReadingResultRequest(
    @NotNull TranscriptOutcome outcome,
    ReadingFailureCode failureCode,
    Integer engineVersion,
    List<@Valid @NotNull ReadingLineRequest> lines) {

  public RecordReadingResultCommand toCommand() {
    return new RecordReadingResultCommand(
        outcome,
        failureCode,
        engineVersion,
        lines == null ? List.of() : lines.stream().map(ReadingLineRequest::toLine).toList());
  }

  public record ReadingLineRequest(@NotNull List<@Valid @NotNull ReadingPieceRequest> pieces) {
    ReadingLine toLine() {
      return new ReadingLine(pieces.stream().map(ReadingPieceRequest::toPiece).toList());
    }
  }

  /** {@code uncertain} is false when absent. */
  public record ReadingPieceRequest(
      @NotNull String text, @Valid ReadingsRequest readings, Boolean uncertain) {
    public ReadingPiece toPiece() {
      return new ReadingPiece(
          text, readings == null ? null : readings.toReadings(), Boolean.TRUE.equals(uncertain));
    }
  }

  public record ReadingsRequest(String kana, String pinyin, String zhuyin) {
    Readings toReadings() {
      return new Readings(kana, pinyin, zhuyin);
    }
  }
}
