package io.trellis.learningcontent.web.rest.dto.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import jakarta.validation.constraints.NotNull;

public record ReportTranslationKeyRefusedRequest(
    @NotNull TranslationAiProvider provider, @NotNull Long revision) {}
