package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.usecase.saving.SaveSentenceCommand;
import jakarta.validation.constraints.NotNull;

/** Body of {@code POST /api/review/sentences}; validated in full by the application layer. */
public record SaveSentenceRequest(
    @NotNull String videoId,
    String transcriptId,
    @NotNull Long startMs,
    @NotNull Long endMs,
    @NotNull String sentence,
    String translation,
    @NotNull String language,
    String videoTitle,
    Boolean spokenInVideo) {

  public SaveSentenceCommand toCommand() {
    return new SaveSentenceCommand(
        videoId,
        transcriptId,
        startMs,
        endMs,
        sentence,
        translation,
        language,
        videoTitle,
        spokenInVideo);
  }
}
