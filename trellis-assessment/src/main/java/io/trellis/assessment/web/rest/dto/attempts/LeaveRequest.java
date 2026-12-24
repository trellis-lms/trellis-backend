package io.trellis.assessment.web.rest.dto.attempts;

import io.trellis.assessment.api.dto.LeaveKind;
import io.trellis.assessment.domain.attempt.model.LeaveReport;
import java.time.Instant;

/**
 * @param clientEventId chosen by the client, so that sending it again counts once
 */
public record LeaveRequest(
    String clientEventId, LeaveKind kind, Instant leftAt, Instant returnedAt) {
  public LeaveReport toReport() {
    return new LeaveReport(clientEventId, kind, leftAt, returnedAt);
  }
}
