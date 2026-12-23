package io.trellis.classroom.application.teachingclass.validation;

import io.trellis.classroom.api.error.ClassroomMessages;
import io.trellis.classroom.api.error.ClassroomViolationCodes;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import org.springframework.stereotype.Component;

/** Limits count characters as people see them, as the VARCHAR columns do, not UTF-16 units. */
@Component
public class ClassDetailsValidator implements CommandValidator<ClassDetails> {
  public static final int MAX_NAME = 120;
  public static final int MAX_DESCRIPTION = 1000;

  @Override
  public void validate(
      final RequestContext ctx, final ClassDetails details, final Violations violations) {
    violations.check(
        !details.name().isEmpty(),
        ClassroomMessages.Fields.NAME,
        ClassroomViolationCodes.REQUIRED,
        ClassroomMessages.FIELD_REQUIRED.formatted(ClassroomMessages.Fields.NAME));
    checkLength(violations, ClassroomMessages.Fields.NAME, details.name(), MAX_NAME);
    checkLength(
        violations, ClassroomMessages.Fields.DESCRIPTION, details.description(), MAX_DESCRIPTION);
  }

  private static void checkLength(
      final Violations violations, final String field, final String value, final int max) {
    violations.check(
        value == null || value.codePointCount(0, value.length()) <= max,
        field,
        ClassroomViolationCodes.TOO_LONG,
        ClassroomMessages.FIELD_TOO_LONG.formatted(field, max));
  }
}
