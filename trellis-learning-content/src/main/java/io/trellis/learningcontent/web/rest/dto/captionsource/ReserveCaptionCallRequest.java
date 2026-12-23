package io.trellis.learningcontent.web.rest.dto.captionsource;

import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.application.video.usecase.captionsource.ReserveCaptionCallCommand;
import jakarta.validation.constraints.NotNull;

public record ReserveCaptionCallRequest(@NotNull String key, @NotNull Long costMicros) {

  public ReserveCaptionCallCommand toCommand(final CaptionSource source) {
    return new ReserveCaptionCallCommand(source, key, costMicros);
  }
}
