package io.trellis.assessment.application.round.usecase.participants;

import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundParticipantStatus;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import java.util.Set;

/** The filters a teacher sends for a round's participants, all combined. */
public record ParticipantQuery(
    String q,
    String classId,
    RoundSeatEntry entry,
    RoundParticipantStatus status,
    Set<PaperStatus> paperStatuses) {

  public ParticipantQuery {
    q = q == null || q.isBlank() ? null : q.strip();
    classId = classId == null || classId.isBlank() ? null : classId;
    paperStatuses = paperStatuses == null ? Set.of() : Set.copyOf(paperStatuses);
  }
}
