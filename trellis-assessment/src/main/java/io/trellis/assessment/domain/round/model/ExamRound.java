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

  /**
   * Given to its students: scheduled while the opening time is ahead, else open. A round opens
   * once, and {@code publishedAt} says when.
   */
  public ExamRound assigned(final Instant now) {
    if (settings.opensAt() != null && now.isBefore(settings.opensAt())) {
      return moved(RoundState.SCHEDULED, settings, publishedAt, closedAt, now);
    }
    return opened(now);
  }

  /** Opening before the planned time makes that time now. */
  public ExamRound opened(final Instant now) {
    final boolean early = settings.opensAt() != null && now.isBefore(settings.opensAt());
    return moved(RoundState.OPEN, early ? settings.openingAt(now) : settings, now, closedAt, now);
  }

  /**
   * When its teacher ended it under the running papers, by cancelling it or closing it ahead of its
   * closing time; null when nobody did.
   */
  public Instant stoppedAt() {
    if (state == RoundState.CANCELLED) {
      return updatedAt;
    }
    final boolean early =
        closedAt != null && (settings.closesAt() == null || closedAt.isBefore(settings.closesAt()));
    return early ? closedAt : null;
  }

  public ExamRound closed(final Instant at, final Instant now) {
    final Instant published = publishedAt == null ? settings.opensAt() : publishedAt;
    return moved(RoundState.CLOSED, settings, published, at, now);
  }

  public ExamRound cancelled(final Instant now) {
    return moved(RoundState.CANCELLED, settings, publishedAt, closedAsOf(now), now);
  }

  public ExamRound archived(final Instant now) {
    return moved(RoundState.ARCHIVED, settings, publishedAt, closedAsOf(now), now);
  }

  private ExamRound moved(
      final RoundState nextState,
      final RoundSettings nextSettings,
      final Instant published,
      final Instant closed,
      final Instant now) {
    return new ExamRound(
        id,
        ownerId,
        questionSetId,
        revision,
        nextSettings,
        nextState,
        published,
        closed,
        version + 1,
        createdAt,
        now);
  }

  /**
   * The settings as an edit stores them. A round opened without times has no opening; once it is
   * given a closing time it needs both ends, and it opened when it was published.
   */
  public RoundSettings withImpliedOpening(final RoundSettings next) {
    final boolean implied =
        state == RoundState.OPEN
            && settings.opensAt() == null
            && next.opensAt() == null
            && next.closesAt() != null;
    return implied ? next.openingAt(publishedAt) : next;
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
