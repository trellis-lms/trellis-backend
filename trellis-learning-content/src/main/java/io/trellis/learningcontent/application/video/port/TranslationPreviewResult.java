package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import java.util.List;

/**
 * @param lines one per asked line when the outcome is OK, else empty
 * @param sent false only when the request surely never left, such as a refused connection
 */
public record TranslationPreviewResult(
    TranslationProviderTestOutcome outcome, List<String> lines, boolean sent) {}
