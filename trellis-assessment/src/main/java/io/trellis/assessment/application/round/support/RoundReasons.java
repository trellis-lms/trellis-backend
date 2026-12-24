package io.trellis.assessment.application.round.support;

import io.trellis.assessment.api.error.AssessmentErrors;

/** The reason a teacher gives for a change that touches work already given. */
public final class RoundReasons {
  public static final int MAX_LENGTH = 500;

  private RoundReasons() {}

  /** The trimmed reason; blank or too long is refused. */
  public static String require(final String reason) {
    final String trimmed = reason == null ? "" : reason.strip();
    if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH) {
      throw AssessmentErrors.roundReasonRequired(MAX_LENGTH);
    }
    return trimmed;
  }
}
