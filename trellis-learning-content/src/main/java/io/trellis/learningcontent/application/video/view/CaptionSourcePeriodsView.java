package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionSource;
import jakarta.validation.constraints.NotNull;

/** The last 7 and 30 UTC days of one source, today included. */
public record CaptionSourcePeriodsView(
    @NotNull CaptionSource source,
    @NotNull CaptionPeriodTotalsView last7Days,
    @NotNull CaptionPeriodTotalsView last30Days) {}
