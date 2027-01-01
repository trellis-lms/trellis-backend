package io.trellis.learningcontent.application.wordmeaning.port;

import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;
import io.trellis.learningcontent.domain.wordmeaning.model.WordMeaning;

/**
 * What came of asking one provider.
 *
 * @param outcome {@code OK} only when {@code meaning} is there
 * @param meaning with its pronunciation as written, not checked yet; null unless {@code OK}
 * @param sense the number of the offered sense the model picked, 0 when none; not checked yet
 */
public record WordAnswer(
    TranslationProviderTestOutcome outcome,
    WordMeaning meaning,
    int sense,
    long inputTokens,
    long outputTokens) {}
