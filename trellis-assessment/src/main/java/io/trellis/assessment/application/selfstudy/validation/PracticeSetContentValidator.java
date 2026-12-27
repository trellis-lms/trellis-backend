package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class PracticeSetContentValidator implements CommandValidator<PracticeSetContent> {
  static final int MAX_TITLE = 120;
  static final int MAX_SUBJECT = 60;
  static final int MAX_TEXT = 50_000;
  static final int MAX_QUESTIONS = 1_000;
  static final int MAX_PICTURES = 50;

  /** All question contents together: the text's own limit with room for their encoding. */
  static final int MAX_CONTENTS = 200_000;

  private static final char NUL = 0;

  private static final Set<MistakeKind> OWN_KINDS =
      EnumSet.of(
          MistakeKind.SINGLE,
          MistakeKind.MULTIPLE,
          MistakeKind.STATEMENTS,
          MistakeKind.FILL_BLANK,
          MistakeKind.ESSAY);

  @Override
  public void validate(
      final RequestContext ctx, final PracticeSetContent content, final Violations violations) {
    required(violations, AssessmentMessages.Fields.TITLE, content.title());
    required(violations, AssessmentMessages.Fields.TEXT, content.text());
    bounded(violations, AssessmentMessages.Fields.TITLE, content.title(), MAX_TITLE);
    bounded(violations, AssessmentMessages.Fields.SUBJECT, content.subject(), MAX_SUBJECT);
    bounded(violations, AssessmentMessages.Fields.TEXT, content.text(), MAX_TEXT);

    violations.check(
        content.pictureRefs().size() <= MAX_PICTURES,
        AssessmentMessages.Fields.PICTURES,
        AssessmentViolationCodes.COUNT,
        AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE.formatted(
            AssessmentMessages.Fields.PICTURES, 0, MAX_PICTURES));
    violations.check(
        content.questionContents().size() <= MAX_QUESTIONS,
        AssessmentMessages.Fields.QUESTIONS,
        AssessmentViolationCodes.COUNT,
        AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE.formatted(
            AssessmentMessages.Fields.QUESTIONS, 0, MAX_QUESTIONS));
    final long length = content.questionContents().stream().mapToLong(String::length).sum();
    violations.check(
        length <= MAX_CONTENTS,
        AssessmentMessages.Fields.QUESTIONS,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.FIELD_TOO_LONG.formatted(
            AssessmentMessages.Fields.QUESTIONS, MAX_CONTENTS));
    final long explained =
        content.questions().stream()
            .map(PracticeSetContent.Question::explanation)
            .filter(Objects::nonNull)
            .mapToLong(String::length)
            .sum();
    violations.check(
        explained <= MAX_TEXT,
        AssessmentMessages.Fields.QUESTIONS,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.FIELD_TOO_LONG.formatted(AssessmentMessages.Fields.QUESTIONS, MAX_TEXT));
    violations.check(
        content.questions().stream()
            .map(PracticeSetContent.Question::kind)
            .filter(Objects::nonNull)
            .allMatch(OWN_KINDS::contains),
        AssessmentMessages.Fields.QUESTIONS,
        AssessmentViolationCodes.NOT_ALLOWED,
        AssessmentMessages.FIELD_NOT_ALLOWED.formatted(AssessmentMessages.Fields.QUESTIONS));
    content.questions().stream()
        .map(PracticeSetContent.Question::explanation)
        .filter(Objects::nonNull)
        .forEach(
            explanation -> readable(violations, AssessmentMessages.Fields.QUESTIONS, explanation));
    content
        .questionContents()
        .forEach(
            question -> {
              required(violations, AssessmentMessages.Fields.QUESTIONS, question);
              readable(violations, AssessmentMessages.Fields.QUESTIONS, question);
            });
  }

  private static void required(
      final Violations violations, final String field, final String value) {
    violations.check(
        !value.isBlank(),
        field,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FIELD_REQUIRED.formatted(field));
  }

  private static void bounded(
      final Violations violations, final String field, final String value, final int max) {
    violations.check(
        value.length() <= max,
        field,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.FIELD_TOO_LONG.formatted(field, max));
    readable(violations, field, value);
  }

  /** The database stores no NUL character. */
  private static void readable(
      final Violations violations, final String field, final String value) {
    violations.check(
        value.indexOf(NUL) < 0,
        field,
        AssessmentViolationCodes.NOT_ALLOWED,
        AssessmentMessages.FIELD_UNREADABLE.formatted(field));
  }
}
