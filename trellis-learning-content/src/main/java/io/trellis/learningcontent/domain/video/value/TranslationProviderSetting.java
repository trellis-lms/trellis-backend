package io.trellis.learningcontent.domain.video.value;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;

/** One provider as an administrator set it; its place in the list is its order of use. */
public record TranslationProviderSetting(
    TranslationAiProvider provider, boolean enabled, String model) {}
