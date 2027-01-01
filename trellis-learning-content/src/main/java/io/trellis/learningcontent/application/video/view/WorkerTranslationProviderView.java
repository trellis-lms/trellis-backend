package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import jakarta.validation.constraints.NotNull;

/**
 * A provider as the worker uses it; {@code revision} names the key in the worker's reports, and
 * {@code limited} asks it to say when the key answers again.
 */
public record WorkerTranslationProviderView(
    @NotNull TranslationAiProvider provider,
    @NotNull String model,
    @NotNull String revision,
    @NotNull boolean limited,
    @NotNull String key) {

  @Override
  public String toString() {
    return "WorkerTranslationProviderView[provider=" + provider + ", revision=" + revision + "]";
  }
}
