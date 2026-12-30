package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;

/**
 * @param model null tests the saved model
 */
public record TestTranslationProviderCommand(TranslationAiProvider provider, String model) {}
