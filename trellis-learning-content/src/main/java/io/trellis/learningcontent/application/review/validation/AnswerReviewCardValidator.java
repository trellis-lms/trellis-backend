package io.trellis.learningcontent.application.review.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.usecase.studying.AnswerReviewCardCommand;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Validates the shape of a review answer; the card and its version are checked under the lock. */
@Component
public class AnswerReviewCardValidator implements CommandValidator<AnswerReviewCardCommand> {
  private static final Pattern CLIENT_REVIEW_ID = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");

  @Override
  public void validate(
      final RequestContext ctx,
      final AnswerReviewCardCommand command,
      final Violations violations) {
    violations.check(
        command.clientReviewId() != null
            && CLIENT_REVIEW_ID.matcher(command.clientReviewId()).matches(),
        "clientReviewId",
        VideoValidationCodes.INVALID,
        "clientReviewId must be 1 to 64 letters, digits, '-' or '_'");
    violations.check(
        command.cardId() != null && !command.cardId().isBlank(),
        "cardId",
        VideoValidationCodes.REQUIRED,
        "cardId is required");
    violations.check(
        command.rating() != null, "rating", VideoValidationCodes.REQUIRED, "rating is required");
    violations.check(
        command.expectedVersion() != null && command.expectedVersion() >= 0,
        "expectedVersion",
        VideoValidationCodes.REQUIRED,
        "expectedVersion is required");
    violations.check(
        command.durationMs() == null || command.durationMs() >= 0,
        "durationMs",
        VideoValidationCodes.OUT_OF_RANGE,
        "durationMs must not be negative");
  }
}
