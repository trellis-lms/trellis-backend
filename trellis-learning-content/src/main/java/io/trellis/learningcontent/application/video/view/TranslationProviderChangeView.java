package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderChangeKind;
import jakarta.validation.constraints.NotNull;

/** {@code provider} is null when the limits changed. */
public record TranslationProviderChangeView(
    @NotNull TranslationProviderChangeKind kind, TranslationAiProvider provider) {}
