package io.trellis.learningcontent.application.review.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.usecase.sorting.RecordWordTopicCommand;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Component;

/** A sorted word has a topic and no suggestions; an unclear one has at most two, all different. */
@Component
public class RecordWordTopicValidator implements CommandValidator<RecordWordTopicCommand> {
  private static final String FIELD = "suggestions";

  @Override
  public void validate(
      final RequestContext ctx, final RecordWordTopicCommand command, final Violations violations) {
    final List<WordTopic> suggestions = command.suggestions();
    violations.check(
        suggestions.size() <= ReviewCard.MAX_TOPIC_SUGGESTIONS
            && new HashSet<>(suggestions).size() == suggestions.size(),
        FIELD,
        VideoValidationCodes.OUT_OF_RANGE,
        "suggestions must hold at most 2 different topics");
    violations.check(
        command.topic() == null || suggestions.isEmpty(),
        FIELD,
        VideoValidationCodes.INVALID,
        "suggestions are only for a word with no topic");
  }
}
