package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.api.dto.TranslationProviderTestOutcome;

public interface TranslationProviderGateway {
  /**
   * One tiny call with the key and model; never throws for anything the provider or network does.
   */
  TranslationProviderTestOutcome test(TranslationAiProvider provider, String model, String key);
}
