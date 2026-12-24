package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.usecase.saving.SaveWordCommand;
import io.trellis.learningcontent.domain.review.model.PartOfSpeech;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Body of {@code POST /api/review/words}; validated in full by the application layer. */
public record SaveWordRequest(
    @NotNull String surface,
    String meaning,
    @NotNull String language,
    PartOfSpeech partOfSpeech,
    List<String> pronunciation,
    @NotNull @Valid Source source) {

  /** The sentence the word was met in. */
  public record Source(
      @NotNull String videoId,
      String transcriptId,
      @NotNull Long startMs,
      @NotNull Long endMs,
      @NotNull String sentence) {}

  public SaveWordCommand toCommand() {
    return new SaveWordCommand(
        surface,
        meaning,
        language,
        partOfSpeech,
        pronunciation,
        new SaveWordCommand.SentenceSource(
            source.videoId(),
            source.transcriptId(),
            source.startMs(),
            source.endMs(),
            source.sentence()));
  }
}
