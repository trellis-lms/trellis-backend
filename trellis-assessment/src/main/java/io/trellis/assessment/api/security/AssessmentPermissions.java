package io.trellis.assessment.api.security;

import io.trellis.common.security.PermissionCatalog;

/**
 * Permissions of the Assessment module. None yet: the item-set stories add them together with the
 * use cases they guard and seed them through {@code db/changelog/schema/assessment/}.
 */
@PermissionCatalog
public final class AssessmentPermissions {
  private AssessmentPermissions() {}
}
