package io.trellis.learningcontent.application.review.support;

import io.trellis.common.id.EntityIds;
import io.trellis.learningcontent.api.error.ReviewErrors;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Loads a card the caller owns by its wire id. Unknown, malformed and another learner's all answer
 * the same not-found, so a card's existence is never confirmed.
 */
@Service
@RequiredArgsConstructor
public class ReviewCardLoader {
  private final ReviewCardRepository cards;

  public long parse(final String id) {
    try {
      return EntityIds.parse(id);
    } catch (IllegalArgumentException malformed) {
      throw ReviewErrors.cardNotFound(id);
    }
  }

  public ReviewCard requireOwned(final long learnerId, final String id) {
    return cards.findOwned(parse(id), learnerId).orElseThrow(() -> ReviewErrors.cardNotFound(id));
  }

  /** The same, locked for the rest of the transaction. */
  public ReviewCard lockOwned(final long learnerId, final String id) {
    return cards.lockOwned(parse(id), learnerId).orElseThrow(() -> ReviewErrors.cardNotFound(id));
  }
}
