package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.CaptionSource;
import java.time.LocalDate;

public record CaptionUsageRecord(
    CaptionSource source, LocalDate day, int calls, int successes, long costMicros) {}
