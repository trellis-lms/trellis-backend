package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/** Sums over a number of UTC days; cost is in millionths of a dollar. */
public record CaptionPeriodTotalsView(
    @NotNull int calls, @NotNull int successes, @NotNull long costMicros) {}
