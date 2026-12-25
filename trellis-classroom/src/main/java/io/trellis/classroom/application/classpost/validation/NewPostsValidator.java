package io.trellis.classroom.application.classpost.validation;

import io.trellis.classroom.api.error.ClassroomMessages;
import io.trellis.classroom.api.error.ClassroomViolationCodes;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import org.springframework.stereotype.Component;

@Component
public class NewPostsValidator implements CommandValidator<NewPosts> {
  public static final int MAX_CLASSES = 50;

  @Override
  public void validate(
      final RequestContext ctx, final NewPosts posts, final Violations violations) {
    violations.check(
        !posts.classIds().isEmpty(),
        ClassroomMessages.Fields.CLASS_IDS,
        ClassroomViolationCodes.REQUIRED,
        ClassroomMessages.FIELD_REQUIRED.formatted(ClassroomMessages.Fields.CLASS_IDS));
    violations.check(
        posts.classIds().size() <= MAX_CLASSES,
        ClassroomMessages.Fields.CLASS_IDS,
        ClassroomViolationCodes.TOO_MANY,
        ClassroomMessages.TOO_MANY_CLASSES.formatted(MAX_CLASSES));
    PostRules.check(posts.details(), violations);
  }
}
