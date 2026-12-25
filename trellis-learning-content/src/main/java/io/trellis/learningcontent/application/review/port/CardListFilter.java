package io.trellis.learningcontent.application.review.port;

import io.trellis.learningcontent.application.review.view.ReviewCardStateView;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.WordTopic;

/**
 * The word list's filters; every null part matches all.
 *
 * @param search accent- and case-free text ({@code SearchText.of}); blank matches all
 * @param noTopic only words with no topic yet ({@code topic} is then ignored)
 * @param forgetful only cards forgotten three times or more
 */
public record CardListFilter(
    String search,
    ReviewCardStateView state,
    CardType cardType,
    DeckKind deckKind,
    String videoId,
    Long lessonId,
    WordTopic topic,
    boolean noTopic,
    String language,
    boolean forgetful) {}
