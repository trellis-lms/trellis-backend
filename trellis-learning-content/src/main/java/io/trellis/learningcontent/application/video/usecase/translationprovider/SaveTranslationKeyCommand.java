package io.trellis.learningcontent.application.video.usecase.translationprovider;

import io.trellis.learningcontent.api.dto.TranslationAiProvider;

public record SaveTranslationKeyCommand(TranslationAiProvider provider, String key) {

  @Override
  public String toString() {
    return "SaveTranslationKeyCommand[provider=" + provider + "]";
  }
}
