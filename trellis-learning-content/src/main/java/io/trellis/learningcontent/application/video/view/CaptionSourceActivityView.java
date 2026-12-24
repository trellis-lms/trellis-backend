package io.trellis.learningcontent.application.video.view;

import io.trellis.learningcontent.api.dto.CaptionSource;
import jakarta.validation.constraints.NotNull;

/**
 * What today's calls of one source add up to. {@code settled} counts the calls that have ended,
 * whatever their outcome, so a call still running is not read as a failed one.
 */
public record CaptionSourceActivityView(
    @NotNull CaptionSource source,
    @NotNull int calls,
    @NotNull int settled,
    @NotNull int successes,
    @NotNull long costMicros) {}
