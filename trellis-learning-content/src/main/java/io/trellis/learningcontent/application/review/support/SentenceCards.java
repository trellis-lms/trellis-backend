package io.trellis.learningcontent.application.review.support;

import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.domain.review.model.CardSchedule;
import io.trellis.learningcontent.domain.review.model.CardSentence;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.TopicChoice;
import io.trellis.learningcontent.domain.review.policy.SentenceKeys;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Makes a sentence card once per learner, video and normalized sentence, for a save and for a
 * missed practice alike. Two first saves at once race on the unique index and land once.
 */
@Component
@RequiredArgsConstructor
public class SentenceCards {
  private final ReviewCardRepository cards;

  public Saved saveIfAbsent(
      final long learnerId,
      final LanguageCode language,
      final String sentence,
      final String translation,
      final CardSentence video,
      final Instant now) {
    final String key = SentenceKeys.of(sentence);
    final Optional<ReviewCard> existing =
        cards.lockSentence(learnerId, video.videoId().value(), key);
    if (existing.isPresent()) {
      return new Saved(existing.get(), false);
    }
    final Optional<ReviewCard> inserted =
        cards.insertIfAbsent(
            new ReviewCard(
                null,
                learnerId,
                CardType.SENTENCE,
                language,
                key,
                sentence.strip(),
                translation == null ? "" : translation.strip(),
                "",
                null,
                null,
                null,
                TopicChoice.AUTOMATIC,
                List.of(),
                DeckKind.VIDEO,
                null,
                video,
                CardSchedule.fresh(now),
                null,
                null,
                now,
                now,
                0));
    if (inserted.isPresent()) {
      return new Saved(inserted.get(), true);
    }
    return new Saved(
        cards
            .lockSentence(learnerId, video.videoId().value(), key)
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        LearningContentMessages.REVIEW_CARD_VANISHED_AFTER_INSERT)),
        false);
  }

  /** The card and whether this call made it. */
  public record Saved(ReviewCard card, boolean created) {}
}
