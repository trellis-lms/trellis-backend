package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;

public record TranslationTokenRecord(
    TranslationAiProvider provider, long inputTokens, long outputTokens) {}
