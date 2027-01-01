package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderChangeKind;

/** One thing a save changed; {@code provider} is null for the limits and the routing. */
public record TranslationProviderPolicyChange(
    TranslationProviderChangeKind kind, TranslationAiProvider provider) {}
