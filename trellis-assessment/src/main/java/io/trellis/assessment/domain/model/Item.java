package io.trellis.assessment.domain.model;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.common.validation.Checks;
import java.time.Instant;

/**
 * One item of an item set. The id is stable: editing, reordering or deleting its neighbours never
 * changes it, so an answer or a version can keep naming it. {@code position} only orders the items
 * inside the set; it is not dense after a delete. {@code version} guards edits of this item; moving
 * it does not advance it.
 */
public record Item(
    Long id,
    Long itemSetId,
    int position,
    ItemDefinition details,
    long version,
    Instant createdAt,
    Instant updatedAt) {
  public static final String AGGREGATE_TYPE = "Item";
  private static final long FIRST_VERSION = 1;

  public Item {
    Checks.notNull(id, AssessmentMessages.Fields.ID);
    Checks.notNull(itemSetId, AssessmentMessages.Fields.ITEM_SET_ID);
    Checks.notNull(details, AssessmentMessages.Fields.DETAILS);
  }

  public static Draft draft(
      final Long itemSetId, final int position, final ItemDefinition details, final Instant now) {
    return new Draft(itemSetId, position, details, now);
  }

  public record Draft(Long itemSetId, int position, ItemDefinition details, Instant createdAt) {
    public Draft {
      Checks.notNull(itemSetId, AssessmentMessages.Fields.ITEM_SET_ID);
      Checks.notNull(details, AssessmentMessages.Fields.DETAILS);
      Checks.notNull(createdAt, AssessmentMessages.Fields.CREATED_AT);
    }

    public long version() {
      return FIRST_VERSION;
    }

    public Instant updatedAt() {
      return createdAt;
    }
  }

  public Item edit(final ItemDefinition newDetails, final Instant now) {
    return new Item(id, itemSetId, position, newDetails, version + 1, createdAt, now);
  }

  public Item atPosition(final int newPosition) {
    return new Item(id, itemSetId, newPosition, details, version, createdAt, updatedAt);
  }
}
