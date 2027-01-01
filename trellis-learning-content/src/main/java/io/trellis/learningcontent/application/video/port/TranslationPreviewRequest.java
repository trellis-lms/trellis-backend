package io.trellis.learningcontent.application.video.port;

import java.util.List;

public record TranslationPreviewRequest(
    List<String> lines, String sourceLanguage, String targetLanguage) {}
