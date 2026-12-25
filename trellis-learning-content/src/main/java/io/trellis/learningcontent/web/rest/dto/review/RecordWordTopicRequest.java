package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.usecase.sorting.RecordWordTopicCommand;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Body of {@code PUT /api/review/cards/{id}/topic-result}; a null topic is "no topic". */
public record RecordWordTopicRequest(
    WordTopic topic, @NotNull List<@NotNull WordTopic> suggestions) {

  public RecordWordTopicCommand toCommand() {
    return new RecordWordTopicCommand(topic, List.copyOf(suggestions));
  }
}
