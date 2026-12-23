package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionSource;
import jakarta.validation.constraints.NotNull;

/** What today's calls of one source add up to. */
public record CaptionSourceActivityView(
    @NotNull CaptionSource source,
    @NotNull int calls,
    @NotNull int successes,
    @NotNull long costMicros) {}
