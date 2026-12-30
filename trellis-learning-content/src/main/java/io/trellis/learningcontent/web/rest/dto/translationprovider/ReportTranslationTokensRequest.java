package io.trellis.learningcontent.web.rest.dto.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.application.video.usecase.translationprovider.ReportTranslationTokensCommand;
import jakarta.validation.constraints.NotNull;

public record ReportTranslationTokensRequest(
    @NotNull TranslationAiProvider provider,
    @NotNull Long inputTokens,
    @NotNull Long outputTokens) {

  public ReportTranslationTokensCommand toCommand() {
    return new ReportTranslationTokensCommand(provider, inputTokens, outputTokens);
  }
}
