package io.trellis.assessment.infrastructure.security;

import io.trellis.assessment.application.questionset.port.EnrollmentAccess;
import org.springframework.stereotype.Component;

/** Until courses hold exams, enrolling in one opens none. */
@Component
class NoEnrollmentAccess implements EnrollmentAccess {
  @Override
  public boolean grants(final Long userId, final Long questionSetId) {
    return false;
  }
}
