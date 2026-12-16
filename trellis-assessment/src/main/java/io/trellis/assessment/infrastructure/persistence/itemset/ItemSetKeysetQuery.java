package io.trellis.assessment.infrastructure.persistence.itemset;

import io.trellis.platform.persistence.keyset.FilteredSelect;

/** Which item sets the list may return: the caller's own, nobody else's. */
final class ItemSetKeysetQuery {
  private static final String SELECT = "SELECT s.* FROM item_set s WHERE TRUE";
  private static final String OWNED_BY_CALLER = "s.owner_id = :ownerId";

  private ItemSetKeysetQuery() {}

  static FilteredSelect ownedBy(final Long ownerId) {
    // A null owner binds NULL, which no row equals, so a caller with no account sees nothing.
    return FilteredSelect.from(SELECT).and(OWNED_BY_CALLER).bind("ownerId", ownerId);
  }
}
