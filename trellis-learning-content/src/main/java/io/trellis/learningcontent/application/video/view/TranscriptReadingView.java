package io.trellis.learningcontent.application.video.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.learningcontent.api.dto.ReadingFailureCode;
import io.trellis.learningcontent.api.dto.TranscriptStatus;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The readings of a transcript and where their computation stands. {@code status} is that of the
 * last request: lines of an earlier engine version stay while it is {@code PENDING} or {@code
 * FAILED}.
 *
 * @param failureCode set only when {@code status} is {@code FAILED}
 * @param engineVersion the engine that made the lines; absent while there are none
 * @param lines one per transcript segment, in order; empty until the first result
 */
public record TranscriptReadingView(
    @NotNull String transcriptId,
    @NotNull TranscriptStatus status,
    ReadingFailureCode failureCode,
    Integer engineVersion,
    @NotNull List<ReadingLineView> lines) {

  /** The pieces of one segment; joined, they are its text. */
  public record ReadingLineView(@NotNull List<ReadingPieceView> pieces) {}

  /** {@code uncertain} means the reading may be wrong. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record ReadingPieceView(
      @NotNull String text, ReadingsView readings, @NotNull Boolean uncertain) {}

  /** Japanese has {@code kana}; Chinese has {@code pinyin} and {@code zhuyin}. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record ReadingsView(String kana, String pinyin, String zhuyin) {}
}
