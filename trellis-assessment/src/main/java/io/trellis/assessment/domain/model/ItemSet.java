package io.trellis.assessment.domain.model;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.common.validation.Checks;
import java.time.Instant;

/**
 * The item set aggregate: its own details and owner. Its items are loaded and written through their
 * own port, but every change to them also advances this version, so {@code version} is the version
 * of the whole set and the ETag of reading it. Immutable: each change returns the next state with
 * {@code version + 1}; the repository writes it only if the stored version is still the one that
 * was read (optimistic concurrency).
 *
 * @param ownerId the id of the creator's {@code users} row
 */
public record ItemSet(
    Long id,
    ItemSetDescription details,
    Long ownerId,
    long version,
    Instant createdAt,
    Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "ItemSet";
  private static final long FIRST_VERSION = 1;

  public ItemSet {
    Checks.notNull(id, AssessmentMessages.Fields.ID);
    Checks.notNull(details, AssessmentMessages.Fields.DETAILS);
    Checks.notNull(ownerId, AssessmentMessages.Fields.OWNER_ID);
  }

  public static Draft draft(
      final ItemSetDescription details, final Long ownerId, final Instant now) {
    return new Draft(details, ownerId, now);
  }

  public record Draft(ItemSetDescription details, Long ownerId, Instant createdAt) {
    public Draft {
      Checks.notNull(details, AssessmentMessages.Fields.DETAILS);
      Checks.notNull(ownerId, AssessmentMessages.Fields.OWNER_ID);
      Checks.notNull(createdAt, AssessmentMessages.Fields.CREATED_AT);
    }

    public long version() {
      return FIRST_VERSION;
    }

    public Instant updatedAt() {
      return createdAt;
    }
  }

  public ItemSet edit(final ItemSetDescription newDetails, final Instant now) {
    return new ItemSet(id, newDetails, ownerId, version + 1, createdAt, now);
  }

  /**
   * The same set after a change to its items. Advancing the version is what makes two writers on
   * the same set take turns: the second one finds the version it read already gone.
   */
  public ItemSet itemsChanged(final Instant now) {
    return new ItemSet(id, details, ownerId, version + 1, createdAt, now);
  }

  /** False for everyone when the caller has no user id. */
  public boolean isOwnedBy(final Long userId) {
    return ownerId.equals(userId);
  }
}
