package io.trellis.learningcontent.application.review.support;

import io.trellis.learningcontent.application.review.mapper.ReviewCardMapper;
import io.trellis.learningcontent.application.review.port.CardSourceRepository;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.domain.review.model.CardSource;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Cards with their sentences, read for many cards in one query. */
@Component
@RequiredArgsConstructor
public class ReviewCardViews {
  private final CardSourceRepository sources;

  public ReviewCardView of(final ReviewCard card) {
    return ofAll(List.of(card)).getFirst();
  }

  public List<ReviewCardView> ofAll(final List<ReviewCard> cards) {
    final List<Long> wordIds =
        cards.stream()
            .filter(card -> card.cardType() == CardType.WORD)
            .map(ReviewCard::id)
            .toList();
    final long learnerId = cards.isEmpty() ? 0 : cards.getFirst().learnerId();
    final Map<Long, List<CardSource>> byCard =
        sources.ofCards(wordIds, learnerId).stream()
            .collect(Collectors.groupingBy(CardSource::cardId));
    return cards.stream()
        .map(card -> ReviewCardMapper.toView(card, byCard.getOrDefault(card.id(), List.of())))
        .toList();
  }
}
