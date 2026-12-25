package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.common.validation.Violations;
import java.util.List;
import java.util.Objects;

/** What a reminder must carry: a short text, and no empty list of students. */
public final class ReminderRules {
  public static final int MAX_TEXT = 500;

  private ReminderRules() {}

  /**
   * @param studentIds null for everyone who can still do the lesson
   * @param text already trimmed
   */
  public static void check(
      final List<String> studentIds, final String text, final Violations violations) {
    violations.check(
        studentIds == null
            || !studentIds.isEmpty() && studentIds.stream().allMatch(Objects::nonNull),
        "studentIds",
        LessonContentRules.REQUIRED,
        "choose at least one student");
    violations.check(
        !text.isEmpty() && text.length() <= MAX_TEXT,
        "text",
        LessonContentRules.INVALID,
        "text must be 1 to " + MAX_TEXT + " characters");
  }
}
