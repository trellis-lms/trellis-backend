package io.trellis.learningcontent.web.rest.dto.captionsource;

import jakarta.validation.constraints.NotNull;

public record SaveProviderKeyRequest(@NotNull String key) {

  @Override
  public String toString() {
    return "SaveProviderKeyRequest[]";
  }
}
