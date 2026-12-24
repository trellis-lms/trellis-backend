package io.trellis.learningcontent.application.review.usecase.managing;

import io.trellis.learningcontent.application.review.port.CardSort;
import io.trellis.learningcontent.application.review.view.ReviewCardStateView;
import io.trellis.learningcontent.domain.review.model.CardType;

/**
 * The word list's filters and page.
 *
 * @param topic a topic name, {@code NONE} for words not sorted yet, or null for all
 * @param first page size, clamped
 */
public record ListReviewCardsQuery(
    String q,
    ReviewCardStateView state,
    CardType cardType,
    String deck,
    String topic,
    String language,
    boolean forgetful,
    CardSort sort,
    int first,
    String after) {}
