package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionSource;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record CaptionSourceView(
    @NotNull CaptionSource source,
    @NotNull boolean enabled,
    @NotNull boolean available,
    Long dailyCostCapMicros,
    Integer dailyCallCap,
    Instant restingUntil) {}
