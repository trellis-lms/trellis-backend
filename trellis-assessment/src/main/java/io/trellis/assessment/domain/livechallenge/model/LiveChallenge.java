package io.trellis.assessment.domain.livechallenge.model;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import java.time.Instant;
import lombok.Builder;

/**
 * One room.
 *
 * @param position the current question from 1; 0 before the first
 * @param epoch raised by each process that takes the room over; writes name it
 * @param paused the teacher holds the automatic move to the next question
 */
@Builder(toBuilder = true)
public record LiveChallenge(
    Long id,
    Long classId,
    Long ownerId,
    Long questionSetId,
    int revision,
    LiveRules rules,
    LiveChallengePhase phase,
    int position,
    int questionCount,
    int skippedCount,
    long epoch,
    boolean paused,
    Instant createdAt,
    Instant startedAt,
    Instant finishedAt) {
  public static final String AGGREGATE_TYPE = "LiveChallenge";
}
