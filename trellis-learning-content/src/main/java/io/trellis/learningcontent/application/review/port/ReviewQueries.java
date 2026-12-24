package io.trellis.learningcontent.application.review.port;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.review.view.ReviewCardTotalsView;
import io.trellis.learningcontent.application.review.view.VideoSavedView;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Read side of review: the word list and the home's figures, each one statement. */
public interface ReviewQueries {

  CursorPage<ReviewCard> page(
      long learnerId, CardListFilter filter, CardSort sort, String after, int limit);

  ReviewCardTotalsView totals(long learnerId);

  /** What the player shows as saved in one video. */
  VideoSavedView savedInVideo(long learnerId, String videoId);

  /**
   * Word cards by topic (null = no topic yet), counted in one {@code GROUP BY}.
   *
   * @param learnAheadUntil learning cards due by then count as due today
   * @param nextDayStart reviews due before then count as due today
   */
  List<TopicCounts> topicCounts(
      long learnerId, String language, Instant now, Instant learnAheadUntil, Instant nextDayStart);

  /** The learner's own deck and one deck per video, in one {@code GROUP BY}. */
  List<DeckCounts> deckCounts(long learnerId, Instant now, Instant nextDayStart);

  /**
   * Active cards by the study day they are next due (overdue on {@code today}), from {@code today}
   * on, {@code days} days.
   */
  List<DayCount> forecast(long learnerId, String timeZone, LocalDate today, int days);

  /**
   * @param latestAt when the newest word of the topic was saved
   */
  record TopicCounts(
      String topic,
      int words,
      int known,
      Instant latestAt,
      List<String> languages,
      int learningDue,
      int reviewsDue,
      int fresh) {}

  /**
   * @param videoId null for the learner's own deck
   */
  record DeckCounts(String videoId, String title, int due, int fresh, int total) {}

  record DayCount(LocalDate day, int count) {}
}
