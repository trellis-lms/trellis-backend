package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.usecase.managing.SetCardTopicCommand;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Body of {@code PUT /api/review/cards/topic}; a null topic is "no topic", a choice that is kept.
 */
public record SetCardTopicRequest(@NotNull List<String> cardIds, WordTopic topic) {

  public SetCardTopicCommand toCommand() {
    return new SetCardTopicCommand(cardIds, topic);
  }
}
