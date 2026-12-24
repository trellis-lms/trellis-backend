package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.usecase.managing.ApplyCardActionCommand;
import io.trellis.learningcontent.domain.review.model.CardAction;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Body of {@code POST /api/review/cards/actions}. */
public record ApplyCardActionRequest(@NotNull List<String> cardIds, @NotNull CardAction action) {

  public ApplyCardActionCommand toCommand() {
    return new ApplyCardActionCommand(cardIds, action);
  }
}
