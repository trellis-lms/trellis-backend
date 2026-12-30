package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;

public record ReportTranslationTokensCommand(
    TranslationAiProvider provider, long inputTokens, long outputTokens) {}
