package io.trellis.learningcontent.application.wordmeaning.port;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;

public interface WordMeaningProvider {
  /** One call to a chat provider; never throws for anything the provider or network does. */
  WordAnswer ask(TranslationAiProvider provider, String model, String key, WordQuestion question);
}
