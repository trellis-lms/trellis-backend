package io.trellis.assessment.domain.attempt.model;

import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;

/**
 * One conflict or change of an attempt's binding, kept for the people who look into it.
 *
 * @param attemptId null when a start was refused before a paper existed
 * @param actorId who granted a recovery, otherwise null
 * @param reason why a recovery was granted, otherwise null
 */
public record DeviceEvent(
    Long attemptId,
    Long roundId,
    Taker taker,
    DeviceEventKind kind,
    Long sessionId,
    String deviceHash,
    Long actorId,
    String reason,
    Instant at) {}
