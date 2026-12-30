package io.trellis.learningcontent.web.rest.dto.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderLimit;
import jakarta.validation.constraints.NotNull;

public record ReportTranslationKeyLimitedRequest(
    @NotNull TranslationAiProvider provider,
    @NotNull Long revision,
    @NotNull TranslationProviderLimit limit) {}
