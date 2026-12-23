package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.trellis.learningcontent.api.dto.CaptionSource;

/** {@code key} names this one call, so a repeated request counts once. */
public record ReserveCaptionCallCommand(CaptionSource source, String key, long costMicros) {}
