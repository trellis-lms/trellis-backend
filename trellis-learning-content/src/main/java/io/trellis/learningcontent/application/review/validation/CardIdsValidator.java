package io.trellis.learningcontent.application.review.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.usecase.managing.ApplyCardActionCommand;
import io.trellis.learningcontent.application.review.usecase.managing.SetCardTopicCommand;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import java.util.List;
import org.springframework.stereotype.Component;

/** Validates the card choice of the word list's bulk changes: 1 to 200 cards. */
public final class CardIdsValidator {
  private static final String FIELD = "cardIds";

  private CardIdsValidator() {}

  static void check(final Violations violations, final List<String> cardIds) {
    violations.check(
        cardIds != null
            && !cardIds.isEmpty()
            && cardIds.size() <= ReviewTextLimits.MAX_CARDS_PER_ACTION,
        FIELD,
        VideoValidationCodes.OUT_OF_RANGE,
        "cardIds must hold 1 to 200 cards");
  }

  /** The action's own checks. */
  @Component
  public static class ForActions implements CommandValidator<ApplyCardActionCommand> {
    @Override
    public void validate(
        final RequestContext ctx,
        final ApplyCardActionCommand command,
        final Violations violations) {
      check(violations, command.cardIds());
      violations.check(
          command.action() != null, "action", VideoValidationCodes.REQUIRED, "action is required");
    }
  }

  /** The topic's own checks. */
  @Component
  public static class ForTopic implements CommandValidator<SetCardTopicCommand> {
    @Override
    public void validate(
        final RequestContext ctx, final SetCardTopicCommand command, final Violations violations) {
      check(violations, command.cardIds());
    }
  }
}
