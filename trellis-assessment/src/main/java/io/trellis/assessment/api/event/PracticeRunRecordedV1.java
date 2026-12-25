package io.trellis.assessment.api.event;

import java.time.Instant;

/**
 * Payload of {@code assessment.practice-run.recorded} v1. Must match {@code
 * contracts/events/assessment.practice-run.recorded/v1.schema.json} field for field; change the
 * schema first, and publish a new version for a breaking change.
 *
 * @param practisedAt when the student practised, which may be long before the event arrives
 */
public record PracticeRunRecordedV1(String practiceSetId, String learnerId, Instant practisedAt) {
  public static final String EVENT_TYPE = "assessment.practice-run.recorded";
  public static final int EVENT_VERSION = 1;
}
