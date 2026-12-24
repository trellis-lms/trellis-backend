package io.trellis.assessment.domain.attempt.model;

import io.trellis.assessment.api.dto.LeaveKind;
import java.time.Instant;

/**
 * One leave as the student's device saw it.
 *
 * @param clientEventId chosen by the client, so that sending it again counts once
 * @param returnedAt null while the student has not come back
 */
public record LeaveReport(
    String clientEventId, LeaveKind kind, Instant leftAt, Instant returnedAt) {}
