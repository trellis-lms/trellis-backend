package io.trellis.learningcontent.application.review.port;

import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.WordTopic;

/**
 * Optional narrowing of the cards a queue or a list reads; every null part matches all.
 *
 * @param deckKind with {@code videoId} for a video's deck
 */
public record CardFilter(DeckKind deckKind, String videoId, WordTopic topic, String language) {
  public static final CardFilter ALL = new CardFilter(null, null, null, null);
}
