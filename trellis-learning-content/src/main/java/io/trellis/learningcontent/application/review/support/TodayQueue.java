package io.trellis.learningcontent.application.review.support;

import io.trellis.learningcontent.application.review.port.CardFilter;
import io.trellis.learningcontent.application.review.port.DayCounts;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.port.ReviewLogRepository;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Which cards today's queue holds and what the day's limits still allow. The queue shows them and
 * the home estimates its minutes from how many they are. Runs inside the caller's transaction.
 */
@Component
@RequiredArgsConstructor
public class TodayQueue {
  private final ReviewCardRepository cards;
  private final ReviewLogRepository logs;

  public Cards of(
      final VideoLearner learner,
      final CardFilter filter,
      final Instant now,
      final boolean extraNew) {
    final ZoneId zone = ZoneId.of(learner.timeZone());
    final LocalDate studyDay = StudyDay.of(now, zone);
    final DayCounts done = logs.countsOn(learner.id(), studyDay);

    final int reviewsLeft = Math.max(0, ReviewLimits.REVIEWS_PER_DAY - done.reviewsDone());
    final int newLeft =
        extraNew ? ReviewLimits.EXTRA_NEW : Math.max(0, ReviewLimits.NEW_PER_DAY - done.newDone());
    final int sentencesLeft =
        extraNew
            ? ReviewLimits.EXTRA_NEW
            : Math.max(0, learner.sentenceCardsPerDay() - done.newSentencesDone());

    final List<ReviewCard> learning =
        cards.learningDue(
            learner.id(),
            now,
            now.plus(ReviewLimits.LEARN_AHEAD),
            filter,
            ReviewLimits.LEARNING_READ_MAX);
    final List<ReviewCard> reviews =
        reviewsLeft == 0
            ? List.of()
            : cards.reviewsDue(
                learner.id(), now, StudyDay.nextStart(now, zone), filter, reviewsLeft);
    final int sentenceCap = Math.min(newLeft, sentencesLeft);
    final List<ReviewCard> sentences =
        sentenceCap == 0
            ? List.of()
            : cards.newCards(learner.id(), CardType.SENTENCE, now, filter, sentenceCap);
    final int wordCap = newLeft - sentences.size();
    final List<ReviewCard> words =
        wordCap == 0
            ? List.of()
            : cards.newCards(learner.id(), CardType.WORD, now, filter, wordCap);

    final List<ReviewCard> fresh = new ArrayList<>(sentences);
    fresh.addAll(words);
    fresh.sort(Comparator.comparing(ReviewCard::createdAt).thenComparing(ReviewCard::id));
    return new Cards(learning, reviews, fresh, newLeft, sentencesLeft, reviewsLeft, studyDay);
  }

  /**
   * @param fresh new cards, oldest first
   */
  public record Cards(
      List<ReviewCard> learning,
      List<ReviewCard> reviews,
      List<ReviewCard> fresh,
      int newLeft,
      int sentencesLeft,
      int reviewsLeft,
      LocalDate studyDay) {

    public int size() {
      return learning.size() + reviews.size() + fresh.size();
    }
  }
}
