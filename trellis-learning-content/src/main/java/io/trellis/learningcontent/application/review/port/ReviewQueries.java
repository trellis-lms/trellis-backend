package io.trellis.learningcontent.application.review.port;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.application.review.view.ReviewCardTotalsView;
import io.trellis.learningcontent.application.review.view.VideoSavedView;
import io.trellis.learningcontent.domain.review.model.DeckKind;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.ReviewLog;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Set;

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

  /** The own deck and one deck per video and per lesson, in one {@code GROUP BY}. */
  List<DeckCounts> deckCounts(long learnerId, Instant now, Instant nextDayStart);

  /**
   * Active cards by the study day they are next due (overdue on {@code today}), from {@code today}
   * on, {@code days} days.
   */
  List<DayCount> forecast(long learnerId, ZoneId timeZone, LocalDate today, int days);

  /**
   * The days from {@code from} to {@code to} with a review answer (not undone) or a practice
   * answer.
   */
  Set<LocalDate> studyDays(long learnerId, LocalDate from, LocalDate to);

  /** Answers on cards that were in review, on the study days from {@code from} to {@code to}. */
  RetentionCounts retention(long learnerId, LocalDate from, LocalDate to);

  /** The median time of the newest {@code newest} answers, null when there is none. */
  Double medianAnswerMs(long learnerId, int newest);

  /** The answers of each study day from {@code from} to {@code to} that has any. */
  List<DayAnswers> answersByDay(long learnerId, LocalDate from, LocalDate to);

  /** One study day's answers, newest first. */
  CursorPage<ReviewLog> answersOn(long learnerId, LocalDate day, String after, int limit);

  /** Which of {@code cardIds} the learner still has. */
  Set<Long> existingCards(long learnerId, Collection<Long> cardIds);

  /**
   * The cards {@link #forecast} counts on {@code day}, the longest due first.
   *
   * @param today the current study day; {@code day} is not before it
   */
  CursorPage<ReviewCard> dueOn(
      long learnerId, ZoneId timeZone, LocalDate today, LocalDate day, String after, int limit);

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
   * @param key the video id or lesson id, null for the learner's own deck
   */
  record DeckCounts(DeckKind kind, String key, String title, int due, int fresh, int total) {}

  record DayCount(LocalDate day, int count) {}

  /**
   * @param known answers rated good or easy
   */
  record RetentionCounts(int answers, int known) {}

  record DayAnswers(
      LocalDate day, int answers, int again, int hard, int good, int easy, long durationMs) {}
}
