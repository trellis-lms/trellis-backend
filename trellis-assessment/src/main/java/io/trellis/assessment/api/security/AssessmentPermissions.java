package io.trellis.assessment.api.security;

import io.trellis.assessment.AssessmentModule;
import io.trellis.common.security.PermissionCatalog;

/**
 * Permissions of the Assessment module, seeded to {@code instructor} by {@code
 * schema/assessment/002-question-permissions.sql}. Holding one is not enough to reach a bank,
 * question or exam: only its owner may.
 */
@PermissionCatalog(module = AssessmentModule.NAME)
public final class AssessmentPermissions {
  /** Read the banks, questions and exams the caller owns. */
  public static final String QUESTION_SET_READ = "question-set:read";

  /** Create and change the banks, questions and exams the caller owns. */
  public static final String QUESTION_SET_MANAGE = "question-set:manage";

  private AssessmentPermissions() {}
}
