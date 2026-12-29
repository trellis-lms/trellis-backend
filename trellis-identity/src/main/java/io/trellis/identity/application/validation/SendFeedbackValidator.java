package io.trellis.identity.application.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.identity.api.dto.FeedbackLimits;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.usecase.feedback.SendFeedbackCommand;
import io.trellis.identity.domain.feedback.PagePath;
import org.springframework.stereotype.Component;

/** Feedback is plain text, and its page is a bounded path inside the app. */
@Component
public class SendFeedbackValidator implements CommandValidator<SendFeedbackCommand> {
  private static final String INVALID = "INVALID";
  private static final String TOO_LONG = "TOO_LONG";
  private static final String MESSAGE_FIELD = "message";
  private static final String PAGE_PATH_FIELD = "pagePath";

  @Override
  public void validate(
      final RequestContext ctx, final SendFeedbackCommand command, final Violations violations) {
    violations.check(
        command.message().chars().noneMatch(SendFeedbackValidator::isForbidden),
        MESSAGE_FIELD,
        INVALID,
        IdentityMessages.FEEDBACK_MESSAGE_NOT_PLAIN_TEXT);

    final String pagePath = command.pagePath();
    if (pagePath == null) {
      return;
    }
    violations.check(
        PagePath.isLocalPath(pagePath),
        PAGE_PATH_FIELD,
        INVALID,
        IdentityMessages.FEEDBACK_PAGE_PATH_INVALID);
    violations.check(
        pagePath.length() <= FeedbackLimits.PAGE_PATH_MAX_LENGTH,
        PAGE_PATH_FIELD,
        TOO_LONG,
        IdentityMessages.FEEDBACK_PAGE_PATH_TOO_LONG.formatted(
            FeedbackLimits.PAGE_PATH_MAX_LENGTH));
  }

  // Line breaks and tabs are part of ordinary text; NUL and the rest are not.
  private static boolean isForbidden(final int character) {
    return Character.isISOControl(character)
        && character != '\n'
        && character != '\r'
        && character != '\t';
  }
}
