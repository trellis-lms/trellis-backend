package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.api.dto.CaptionReservationState;
import io.trellis.learningcontent.api.dto.CaptionSource;
import java.time.Instant;
import java.time.LocalDate;

public record CaptionReservationRecord(
    String key,
    CaptionSource source,
    LocalDate day,
    CaptionReservationState state,
    long costMicros,
    Instant createdAt) {}
