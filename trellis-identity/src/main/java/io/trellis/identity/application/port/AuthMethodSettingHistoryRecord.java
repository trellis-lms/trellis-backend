package io.trellis.identity.application.port;

import java.time.Instant;

/** A stored revision; {@code changedBy} is an actor id, not yet a person. */
public record AuthMethodSettingHistoryRecord(
    long revision,
    boolean password,
    boolean google,
    boolean selfTeaching,
    String reason,
    String changedBy,
    Instant changedAt) {}
