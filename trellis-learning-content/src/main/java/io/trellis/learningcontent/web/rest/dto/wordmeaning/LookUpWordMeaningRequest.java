package io.trellis.learningcontent.web.rest.dto.wordmeaning;

import io.trellis.learningcontent.application.wordmeaning.usecase.LookUpWordMeaningCommand;
import jakarta.validation.constraints.NotNull;

/** Body of {@code POST /api/video-word-meanings}; validated in full by the application layer. */
public record LookUpWordMeaningRequest(
    @NotNull String word,
    @NotNull String line,
    @NotNull String sourceLanguage,
    @NotNull String targetLanguage,
    String transcriptId) {
  public LookUpWordMeaningCommand toCommand() {
    return new LookUpWordMeaningCommand(word, line, sourceLanguage, targetLanguage, transcriptId);
  }
}
