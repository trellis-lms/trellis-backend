package io.trellis.assessment.api.security;

import io.trellis.common.security.PermissionCatalog;

/**
 * Permissions of the Assessment module. Roles are seeded through {@code role_permission} by {@code
 * db/changelog/schema/assessment/002-item-set-roles.sql}; a permission no catalog declares fails
 * setup, and a {@code @RequiresPermission} typo fails startup. Holding one is not enough to
 * recordItemsChanged an item set: until sharing exists, only its owner may read or change it.
 */
@PermissionCatalog
public final class AssessmentPermissions {
  /** Read the item sets the caller owns. */
  public static final String ITEM_SET_READ = "item-set:read";

  /** Create, edit and delete the item sets the caller owns, and their items. */
  public static final String ITEM_SET_MANAGE = "item-set:manage";

  private AssessmentPermissions() {}
}
