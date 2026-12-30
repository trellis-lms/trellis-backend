package io.trellis.learningcontent.web.rest.dto.translationprovider;

import jakarta.validation.constraints.NotNull;

public record SaveTranslationKeyRequest(@NotNull String key) {

  @Override
  public String toString() {
    return "SaveTranslationKeyRequest[]";
  }
}
