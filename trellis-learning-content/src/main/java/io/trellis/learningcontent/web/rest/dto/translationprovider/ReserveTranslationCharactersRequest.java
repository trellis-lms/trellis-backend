package io.trellis.learningcontent.web.rest.dto.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/** One request about to be sent; {@code key} is the worker's own name for it. */
public record ReserveTranslationCharactersRequest(
    @NotNull @Pattern(regexp = "[A-Za-z0-9-]{8,64}") String key,
    @NotNull TranslationAiProvider provider,
    @NotNull @Positive @Max(ReserveTranslationCharactersRequest.MAX_CHARACTERS) Long characters) {
  // The most one request to Google Cloud Translation may hold.
  public static final long MAX_CHARACTERS = 30_000;
}
