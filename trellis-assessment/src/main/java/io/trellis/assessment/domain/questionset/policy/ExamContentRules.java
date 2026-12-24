package io.trellis.assessment.domain.questionset.policy;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentMessages.Fields;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.domain.question.policy.QuestionBodyRules;
import io.trellis.assessment.domain.questionset.model.ExamContent;
import io.trellis.assessment.domain.questionset.model.ExamItem;
import io.trellis.assessment.domain.questionset.model.ExamSection;
import io.trellis.common.validation.Violations;
import java.math.BigDecimal;

/** The rules of an exam that can be checked before its questions are looked up. */
public final class ExamContentRules {
  public static final int MAX_QUESTIONS = 500;

  /** Distinct pictures one exam may show, over all its questions. */
  public static final int MAX_PICTURES = 50;

  private static final int MAX_SECTIONS = 100;
  private static final int MAX_TITLE = 200;
  private static final int MAX_DESCRIPTION = 2_000;
  private static final int MAX_SUBJECT = 120;
  private static final BigDecimal MIN_POINTS = new BigDecimal("0.01");
  private static final BigDecimal MAX_POINTS = new BigDecimal("100");

  private ExamContentRules() {}

  public static void check(final ExamContent exam, final Violations violations) {
    violations.check(
        !exam.title().isEmpty(),
        Fields.TITLE,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FIELD_REQUIRED.formatted(Fields.TITLE));
    checkLength(violations, Fields.TITLE, exam.title(), MAX_TITLE);
    checkLength(violations, Fields.DESCRIPTION, exam.description(), MAX_DESCRIPTION);
    checkLength(violations, Fields.SUBJECT, exam.subject(), MAX_SUBJECT);
    checkLength(violations, Fields.ESSAY_RUBRIC_LABEL, exam.essayRubricLabel(), MAX_TITLE);
    checkCount(violations, Fields.SECTIONS, exam.sections().size(), MAX_SECTIONS);
    checkCount(
        violations,
        Fields.QUESTIONS,
        exam.sections().stream().mapToInt(section -> section.items().size()).sum(),
        MAX_QUESTIONS);

    for (int s = 0; s < exam.sections().size(); s++) {
      final ExamSection section = exam.sections().get(s);
      final String path = Fields.SECTIONS + "[" + s + "].";
      checkLength(violations, path + Fields.TITLE, section.title(), MAX_TITLE);
      for (int i = 0; i < section.items().size(); i++) {
        checkItem(violations, path + "items[" + i + "]", section.items().get(i));
      }
    }
  }

  private static void checkItem(
      final Violations violations, final String path, final ExamItem item) {
    violations.check(
        item.questionRevisionId() != null || item.question() != null,
        path,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.ITEM_NEEDS_QUESTION.formatted(path));
    final BigDecimal points = item.points();
    violations.check(
        points != null
            && points.compareTo(MIN_POINTS) >= 0
            && points.compareTo(MAX_POINTS) <= 0
            && points.stripTrailingZeros().scale() <= 2,
        path + ".points",
        AssessmentViolationCodes.COUNT,
        AssessmentMessages.POINTS_INVALID.formatted(path + ".points"));
    if (item.question() != null) {
      QuestionBodyRules.check(item.question(), path + ".question.", violations);
    }
  }

  private static void checkLength(
      final Violations violations, final String field, final String value, final int max) {
    violations.check(
        value == null || value.length() <= max,
        field,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.FIELD_TOO_LONG.formatted(field, max));
  }

  private static void checkCount(
      final Violations violations, final String field, final int size, final int max) {
    violations.check(
        size >= 1 && size <= max,
        field,
        AssessmentViolationCodes.COUNT,
        AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE.formatted(field, 1, max));
  }
}
