package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.trellis.learningcontent.api.dto.CaptionProvider;

public record SaveProviderKeyCommand(CaptionProvider provider, String key) {

  @Override
  public String toString() {
    return "SaveProviderKeyCommand[provider=" + provider + "]";
  }
}
