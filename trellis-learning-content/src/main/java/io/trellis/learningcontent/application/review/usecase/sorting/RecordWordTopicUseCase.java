package io.trellis.learningcontent.application.review.usecase.sorting;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.error.ReviewErrors;
import io.trellis.learningcontent.api.security.ReviewPermissions;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.support.OwnedCardIds;
import io.trellis.learningcontent.application.review.view.WordTopicResultView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records the topic the worker sorted a word into. A topic the learner chose is never replaced. The
 * same answer twice leaves the same card, and the card's version does not move, so an answer or an
 * edit in progress still lands.
 */
@Service
@RequiredArgsConstructor
public class RecordWordTopicUseCase {
  private final ReviewCardRepository cards;
  private final ValidationPipeline<RecordWordTopicCommand> validationPipeline;

  @SecurityAudited(value = SecurityAction.WORKER_ACCESS, recordSuccess = false)
  @RequiresPermission(anyOf = ReviewPermissions.RECORD_TOPIC)
  @Transactional
  @Observed(name = "review.word.topic.record")
  public WordTopicResultView execute(
      final RequestContext ctx, final String id, final RecordWordTopicCommand command) {
    validationPipeline.validate(ctx, command);
    final long cardId =
        OwnedCardIds.parse(List.of(id)).stream()
            .findFirst()
            .orElseThrow(() -> ReviewErrors.cardNotFound(id));
    if (cards.applySortedTopic(cardId, command.topic(), command.suggestions())) {
      return new WordTopicResultView(true);
    }
    if (!cards.exists(cardId)) {
      throw ReviewErrors.cardNotFound(id);
    }
    return new WordTopicResultView(false);
  }
}
