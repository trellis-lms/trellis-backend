package io.trellis.assessment.domain.round.model;

import io.trellis.assessment.api.dto.RoundState;
import java.time.Instant;

/**
 * An exam given to classes or students. It pins one saved revision of the exam, so saving the exam
 * again changes nothing here.
 *
 * @param version the ETag; it moves with every stored change of the round itself
 */
public record ExamRound(
    Long id,
    Long ownerId,
    Long questionSetId,
    int revision,
    RoundSettings settings,
    RoundState state,
    Instant publishedAt,
    Instant closedAt,
    long version,
    Instant createdAt,
    Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "ExamRound";

  public static ExamRound draft(
      final Long ownerId,
      final Long questionSetId,
      final int revision,
      final RoundSettings settings,
      final Instant now) {
    return new ExamRound(
        null,
        ownerId,
        questionSetId,
        revision,
        settings,
        RoundState.DRAFT,
        null,
        null,
        1L,
        now,
        now);
  }

  public boolean isOwnedBy(final Long userId) {
    return ownerId.equals(userId);
  }

  /** The state at that moment, which the stored state may not have caught up with. */
  public RoundState stateAt(final Instant now) {
    if (state != RoundState.SCHEDULED && state != RoundState.OPEN) {
      return state;
    }
    if (settings.closesAt() != null && !now.isBefore(settings.closesAt())) {
      return RoundState.CLOSED;
    }
    if (state == RoundState.OPEN
        || settings.opensAt() == null
        || !now.isBefore(settings.opensAt())) {
      return RoundState.OPEN;
    }
    return RoundState.SCHEDULED;
  }

  /** When it stopped taking work, or null while it still may. */
  public Instant closedAsOf(final Instant now) {
    if (closedAt != null) {
      return closedAt;
    }
    return stateAt(now) == RoundState.CLOSED ? settings.closesAt() : null;
  }

  public ExamRound edited(final RoundSettings next, final Instant now) {
    return new ExamRound(
        id,
        ownerId,
        questionSetId,
        revision,
        next,
        state,
        publishedAt,
        closedAt,
        version + 1,
        createdAt,
        now);
  }
}
