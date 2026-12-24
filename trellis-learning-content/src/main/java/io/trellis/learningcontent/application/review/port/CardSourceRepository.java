package io.trellis.learningcontent.application.review.port;

import io.trellis.learningcontent.domain.review.model.CardSource;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Port to {@code review_card_source}. Runs inside the caller's transaction. */
public interface CardSourceRepository {

  /** Adds the sentence unless the card has it already (same video and start); the saved one. */
  Optional<CardSource> addIfAbsent(CardSource source);

  Optional<CardSource> findOwned(long sourceId, long cardId, long learnerId);

  /** The card's sentence at this place of a video, if it has it. */
  Optional<CardSource> findBySentence(long cardId, String videoId, long startMs);

  void delete(long sourceId);

  int countOfCard(long cardId);

  /** The sentences of many cards in one query, each card's oldest first. */
  List<CardSource> ofCards(Collection<Long> cardIds, long learnerId);
}
