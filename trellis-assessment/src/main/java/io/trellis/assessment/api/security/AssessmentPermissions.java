package io.trellis.assessment.api.security;

import io.trellis.assessment.AssessmentModule;
import io.trellis.common.security.PermissionCatalog;

/**
 * Permissions of the Assessment module. None yet: the item-set stories add them together with the
 * use cases they guard and seed them through {@code db/changelog/schema/assessment/}.
 */
@PermissionCatalog(module = AssessmentModule.NAME)
public final class AssessmentPermissions {
  private AssessmentPermissions() {}
}
