package io.trellis.assessment.api.security;

import io.trellis.assessment.AssessmentModule;
import io.trellis.common.security.PermissionCatalog;

/**
 * Permissions of the Assessment module. None yet: the question-set stories add them together with
 * the use cases they guard. The changeset that grants one to a role also inserts its row in the
 * {@code permission} table. Authoring permissions go to {@code instructor}, never to {@code
 * learner}: a student's own practice sets get a separate, owner-scoped permission.
 */
@PermissionCatalog(module = AssessmentModule.NAME)
public final class AssessmentPermissions {
  private AssessmentPermissions() {}
}
