package io.trellis.assessment.application.round.support;

import io.trellis.assessment.domain.round.model.ExamRound;
import io.trellis.assessment.domain.round.model.RoundParticipant;

/**
 * A round one seat may see, with what it keeps about the seat.
 *
 * @param participant null when the round keeps nothing about the seat
 * @param linkClosed the seat reaches the round only through its link, and the link is off
 */
public record SeenRound(ExamRound round, RoundParticipant participant, boolean linkClosed) {
  public boolean barred() {
    return participant != null && participant.barred();
  }
}
