package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import jakarta.validation.constraints.NotNull;

public record TranslationProviderTestView(@NotNull TranslationProviderTestOutcome outcome) {}
