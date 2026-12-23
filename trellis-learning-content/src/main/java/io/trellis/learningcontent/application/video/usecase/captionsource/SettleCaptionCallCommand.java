package io.trellis.learningcontent.application.video.usecase.captionsource;

import io.trellis.learningcontent.api.dto.CaptionCallOutcome;

public record SettleCaptionCallCommand(
    String key, CaptionCallOutcome outcome, long costMicros, long durationMs) {}
