package io.trellis.learningcontent.web.rest.dto.translationprovider;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A model left out is the saved one. */
public record PreviewTranslationRequest(
    @Size(max = 100) String model,
    @NotNull @Size(max = 35) String sourceLanguage,
    @NotNull @Size(max = 35) String targetLanguage,
    @NotNull @Size(max = 4000) String text) {}
