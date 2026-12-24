package io.trellis.classroom.application.classpost.validation;

import io.trellis.classroom.api.error.ClassroomMessages;
import io.trellis.classroom.api.error.ClassroomViolationCodes;
import io.trellis.common.validation.Violations;
import java.util.function.IntPredicate;

/** Limits count characters as people see them, as the database does, not UTF-16 units. */
final class PostRules {
  static final int MAX_TITLE = 160;
  static final int MAX_BODY = 10_000;

  private PostRules() {}

  static void check(final PostDetails details, final Violations violations) {
    checkText(
        violations,
        ClassroomMessages.Fields.TITLE,
        details.title(),
        MAX_TITLE,
        PostRules::breaksOneLine);
    checkText(
        violations,
        ClassroomMessages.Fields.BODY,
        details.body(),
        MAX_BODY,
        PostRules::breaksPlainText);
  }

  private static void checkText(
      final Violations violations,
      final String field,
      final String value,
      final int max,
      final IntPredicate refused) {
    violations.check(
        !value.isEmpty(),
        field,
        ClassroomViolationCodes.REQUIRED,
        ClassroomMessages.FIELD_REQUIRED.formatted(field));
    violations.check(
        value.codePointCount(0, value.length()) <= max,
        field,
        ClassroomViolationCodes.TOO_LONG,
        ClassroomMessages.FIELD_TOO_LONG.formatted(field, max));
    violations.check(
        value.codePoints().noneMatch(refused),
        field,
        ClassroomViolationCodes.INVALID_CHARACTER,
        ClassroomMessages.FIELD_HAS_CONTROL_CHARACTER.formatted(field));
  }

  /** A title is one line: any control character, line break or tab included. */
  private static boolean breaksOneLine(final int codePoint) {
    final int type = Character.getType(codePoint);
    return Character.isISOControl(codePoint)
        || type == Character.LINE_SEPARATOR
        || type == Character.PARAGRAPH_SEPARATOR;
  }

  /** A body keeps its line breaks and tabs. */
  private static boolean breaksPlainText(final int codePoint) {
    return Character.isISOControl(codePoint)
        && codePoint != '\n'
        && codePoint != '\r'
        && codePoint != '\t';
  }
}
