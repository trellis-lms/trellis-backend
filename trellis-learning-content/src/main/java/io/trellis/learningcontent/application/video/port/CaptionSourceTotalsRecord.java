package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.CaptionSource;

/** One source's sums over a long period and over the shorter period that ends it. */
public record CaptionSourceTotalsRecord(
    CaptionSource source,
    int recentCalls,
    int recentSuccesses,
    long recentCostMicros,
    int calls,
    int successes,
    long costMicros) {}
