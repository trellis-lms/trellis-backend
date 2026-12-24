package io.trellis.assessment.application.grading.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.application.round.support.RoundReasons;
import io.trellis.assessment.domain.grading.model.GradeItem;
import io.trellis.assessment.domain.grading.model.ScoreChange;
import io.trellis.assessment.domain.grading.policy.HandMarking;
import io.trellis.common.validation.Violation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Checks the teacher's changes and applies them to the items of the current grade. */
@Service
@RequiredArgsConstructor
public class HandGrading {
  /**
   * @return the current items in their order, the named ones replaced; every problem of the request
   *     is reported at once
   */
  public List<GradeItem> apply(
      final List<GradeItem> current, final Set<Long> manual, final List<ScoreChange> changes) {
    final Map<String, GradeItem> items =
        current.stream()
            .collect(
                Collectors.toMap(
                    item -> item.questionRevisionId().toString(), Function.identity()));
    final Map<Long, GradeItem> changed = new HashMap<>();
    final List<Violation> violations = new ArrayList<>();
    for (int i = 0; i < changes.size(); i++) {
      final ScoreChange change = changes.get(i);
      final String at = AssessmentMessages.Fields.ITEMS_SCORED + "[" + i + "]";
      final String idField = at + "." + AssessmentMessages.Fields.QUESTION_REVISION_ID;
      final GradeItem item = change == null ? null : items.get(change.questionRevisionId());
      if (item == null) {
        violations.add(
            new Violation(
                idField,
                AssessmentViolationCodes.UNKNOWN_ID,
                AssessmentMessages.ATTEMPT_QUESTION_UNKNOWN.formatted(idField)));
        continue;
      }
      if (!manual.contains(item.questionRevisionId())) {
        violations.add(
            new Violation(
                idField,
                AssessmentViolationCodes.NOT_ALLOWED,
                AssessmentMessages.GRADE_QUESTION_NOT_MARKABLE.formatted(idField)));
        continue;
      }
      final String feedback = HandMarking.comment(change.feedback());
      checkPoints(violations, at, change, item);
      if (feedback != null && feedback.length() > HandMarking.MAX_FEEDBACK) {
        final String field = at + "." + AssessmentMessages.Fields.FEEDBACK;
        violations.add(
            new Violation(
                field,
                AssessmentViolationCodes.TOO_LONG,
                AssessmentMessages.FIELD_TOO_LONG.formatted(field, HandMarking.MAX_FEEDBACK)));
      }
      final GradeItem next =
          new GradeItem(item.questionRevisionId(), change.points(), item.maxPoints(), feedback);
      if (changed.put(item.questionRevisionId(), next) != null) {
        violations.add(
            new Violation(
                idField,
                AssessmentViolationCodes.DUPLICATE,
                AssessmentMessages.ATTEMPT_ENTRY_REPEATED.formatted(idField)));
      }
    }
    if (!violations.isEmpty()) {
      throw AssessmentErrors.gradeInvalid(violations);
    }
    return current.stream()
        .map(item -> changed.getOrDefault(item.questionRevisionId(), item))
        .toList();
  }

  /**
   * The reason to keep with the new grade: required when a given score or comment changes, else
   * whatever was written, or null.
   */
  public String reason(
      final List<GradeItem> before, final List<GradeItem> after, final String reason) {
    final String why = HandMarking.comment(reason);
    final boolean missing = why == null && HandMarking.needsReason(before, after);
    final boolean tooLong = why != null && why.length() > RoundReasons.MAX_LENGTH;
    if (missing || tooLong) {
      final String field = AssessmentMessages.Fields.REASON;
      throw AssessmentErrors.gradeInvalid(
          List.of(
              new Violation(
                  field,
                  missing ? AssessmentViolationCodes.REQUIRED : AssessmentViolationCodes.TOO_LONG,
                  AssessmentMessages.REASON_REQUIRED.formatted(RoundReasons.MAX_LENGTH))));
    }
    return why;
  }

  private static void checkPoints(
      final List<Violation> violations,
      final String at,
      final ScoreChange change,
      final GradeItem item) {
    final String field = at + "." + AssessmentMessages.Fields.POINTS;
    if (change.points() == null) {
      violations.add(
          new Violation(
              field,
              AssessmentViolationCodes.REQUIRED,
              AssessmentMessages.FIELD_REQUIRED.formatted(field)));
    } else if (!HandMarking.fits(change.points(), item.maxPoints())) {
      violations.add(
          new Violation(
              field,
              AssessmentViolationCodes.RANGE,
              AssessmentMessages.GRADE_POINTS.formatted(field)));
    }
  }
}
