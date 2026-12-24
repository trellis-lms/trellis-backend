package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.CaptionProvider;
import java.time.LocalDate;

/** What the sources of one paying account added up to on one UTC day. */
public record CaptionAccountUsageRecord(
    CaptionProvider provider,
    LocalDate day,
    int calls,
    int settled,
    int successes,
    long costMicros) {}
