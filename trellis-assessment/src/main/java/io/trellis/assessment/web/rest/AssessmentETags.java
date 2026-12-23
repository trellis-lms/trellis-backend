package io.trellis.assessment.web.rest;

import io.trellis.assessment.api.error.AssessmentErrorCode;
import io.trellis.platform.web.rest.VersionETags;

final class AssessmentETags {
  private AssessmentETags() {}

  static long expectedVersion(final String ifMatch) {
    return VersionETags.parse(ifMatch, AssessmentErrorCode.ASSESSMENT_INVALID_PRECONDITION);
  }
}
