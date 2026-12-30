package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import jakarta.validation.constraints.NotNull;

/** A provider as the worker uses it; {@code revision} names the key when it is refused. */
public record WorkerTranslationProviderView(
    @NotNull TranslationAiProvider provider,
    @NotNull String model,
    @NotNull String revision,
    @NotNull String key) {

  @Override
  public String toString() {
    return "WorkerTranslationProviderView[provider=" + provider + ", revision=" + revision + "]";
  }
}
