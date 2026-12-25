package io.trellis.assessment.web.rest.dto.attempts;

import io.trellis.assessment.api.dto.LeaveKind;
import io.trellis.assessment.domain.attempt.model.LeaveReport;
import java.time.Instant;
import java.util.List;

/**
 * @param clientEventId chosen by the client, so that sending it again counts once
 */
public record LeaveRequest(
    String clientEventId, LeaveKind kind, Instant leftAt, Instant returnedAt) {
  public LeaveReport toReport() {
    return new LeaveReport(clientEventId, kind, leftAt, returnedAt);
  }

  /** A null entry stays in place, to be reported as a missing one. */
  public static List<LeaveReport> reports(final List<LeaveRequest> leaves) {
    return leaves.stream().map(leave -> leave == null ? null : leave.toReport()).toList();
  }
}
