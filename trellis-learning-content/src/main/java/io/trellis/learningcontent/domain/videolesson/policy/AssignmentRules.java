package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.domain.videolesson.value.AssignmentTerms;
import java.time.Instant;

/** What the terms of an assignment must satisfy, every broken rule reported together. */
public final class AssignmentRules {
  public static final int MAX_CLASSES = 100;
  public static final String WINDOW = "WINDOW";
  // Times outside this range are mistakes, and the far ones do not fit a database timestamp.
  private static final Instant EARLIEST = Instant.parse("2000-01-01T00:00:00Z");
  private static final Instant LATEST = Instant.parse("2200-01-01T00:00:00Z");

  private static final String FIELD_CLASSES = "classIds";
  private static final String FIELD_STEPS = "steps";
  private static final String FIELD_DUE = "dueAt";
  private static final String FIELD_OPENS = "opensAt";

  private AssignmentRules() {}

  public static void check(
      final AssignmentTerms terms, final Instant now, final Violations violations) {
    violations.check(
        !terms.classIds().isEmpty(),
        FIELD_CLASSES,
        LessonContentRules.REQUIRED,
        "give the lesson to at least one class");
    violations.check(
        terms.classIds().size() <= MAX_CLASSES,
        FIELD_CLASSES,
        LessonContentRules.TOO_MANY,
        "at most " + MAX_CLASSES + " classes");
    violations.check(
        !terms.steps().isEmpty(),
        FIELD_STEPS,
        LessonContentRules.REQUIRED,
        "choose at least one step");
    checkTime(terms.opensAt(), FIELD_OPENS, violations);
    checkDue(terms.opensAt(), terms.dueAt(), now, violations);
  }

  /** A due date, first set or moved: after the opening time and still ahead. */
  public static void checkDue(
      final Instant opensAt, final Instant dueAt, final Instant now, final Violations violations) {
    checkTime(dueAt, FIELD_DUE, violations);
    violations.check(
        dueAt.isAfter(opensAt),
        FIELD_DUE,
        LessonContentRules.OUT_OF_RANGE,
        "the due date must be after the opening time");
    violations.check(dueAt.isAfter(now), FIELD_DUE, WINDOW, "the due date has passed");
  }

  private static void checkTime(
      final Instant time, final String field, final Violations violations) {
    violations.check(
        !time.isBefore(EARLIEST) && time.isBefore(LATEST),
        field,
        LessonContentRules.OUT_OF_RANGE,
        field + " is not a plausible date");
  }
}
