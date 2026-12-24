package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** One UTC day; cost is in millionths of a dollar. */
public record CaptionUsageDayView(
    @NotNull LocalDate day,
    @NotNull int calls,
    @NotNull int settled,
    @NotNull int successes,
    @NotNull long costMicros) {}
