package io.trellis.learningcontent.application.review.usecase.managing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.CardFilter;
import io.trellis.learningcontent.application.review.port.CardListFilter;
import io.trellis.learningcontent.application.review.port.CardSort;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.support.ReviewCardViews;
import io.trellis.learningcontent.application.review.support.ReviewDecks;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.usecase.library.LibraryPageRequest;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.WordTopic;
import io.trellis.learningcontent.domain.review.policy.SearchText;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * One keyset page of the learner's cards, filtered and sorted as the word list asks. A search
 * ignores case and accents and only filters: the chosen order is kept, so a page never moves.
 */
@Service
@RequiredArgsConstructor
public class ListReviewCardsUseCase {
  /** The {@code topic} value for words not sorted into a topic yet. */
  public static final String NO_TOPIC = "NONE";

  private final VideoLearners learners;
  private final ReviewQueries queries;
  private final ReviewCardViews views;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.cards.list")
  public CursorPage<ReviewCardView> execute(
      final RequestContext ctx, final ListReviewCardsQuery query) {
    final boolean noTopic = NO_TOPIC.equals(query.topic());
    final WordTopic topic = noTopic ? null : topicOf(query.topic());
    final CardFilter deck = ReviewDecks.filterOf(query.deck(), null, null);
    final CardListFilter filter =
        new CardListFilter(
            query.q() == null ? null : SearchText.of(query.q()),
            query.state(),
            query.cardType(),
            deck.deckKind(),
            deck.videoId(),
            deck.lessonId(),
            topic,
            noTopic,
            query.language(),
            query.forgetful());
    final LibraryPageRequest page = new LibraryPageRequest(query.first(), query.after());
    final CursorPage<ReviewCard> cards =
        queries.page(
            learners.resolve(ctx).id(),
            filter,
            query.sort() == null ? CardSort.DUE : query.sort(),
            page.after(),
            page.first());
    return new CursorPage<>(views.ofAll(cards.items()), cards.nextCursor(), cards.hasNext());
  }

  private static WordTopic topicOf(final String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    final boolean known = Arrays.stream(WordTopic.values()).anyMatch(t -> t.name().equals(value));
    final Violations violations = new Violations();
    violations.check(
        known, "topic", VideoValidationCodes.UNSUPPORTED, "topic must be a topic name or NONE");
    violations.throwIfAny();
    return WordTopic.valueOf(value);
  }
}
