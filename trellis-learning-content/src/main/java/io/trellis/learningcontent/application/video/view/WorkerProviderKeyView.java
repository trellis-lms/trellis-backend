package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import jakarta.validation.constraints.NotNull;

/** A key as the worker needs it; {@code revision} names it when the worker reports it refused. */
public record WorkerProviderKeyView(
    @NotNull CaptionProvider provider, @NotNull String revision, @NotNull String key) {

  @Override
  public String toString() {
    return "WorkerProviderKeyView[provider=" + provider + ", revision=" + revision + "]";
  }
}
