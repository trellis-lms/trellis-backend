package io.trellis.learningcontent.domain.video.model;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import java.time.Instant;
import java.time.LocalDate;

/**
 * The signed-in learner of the video study feature, mapped 1-1 to a user ({@code userId}: the id of
 * the {@code users} row, which is also the decimal {@code Actor.id()}). Owns study time zone, the
 * sentence card settings of review and streak state without coupling this module to {@code
 * trellis-identity}. The daily card limits of review are fixed ({@code ReviewLimits}), not stored.
 */
public record VideoLearner(
    Long id,
    Long userId,
    String timeZone,
    boolean sentenceCardsAutomatic,
    int sentenceCardsPerDay,
    int currentStreak,
    int longestStreak,
    LocalDate lastStudyDate,
    Instant createdAt,
    Instant updatedAt,
    long version) {
  public static final String AGGREGATE_TYPE = "VideoLearner";
  public static final String DEFAULT_TIME_ZONE = "UTC";
  public static final boolean DEFAULT_SENTENCE_CARDS_AUTOMATIC = true;
  public static final int DEFAULT_SENTENCE_CARDS_PER_DAY = 5;
  public static final int MAX_SENTENCE_CARDS_PER_DAY = 20;

  public VideoLearner {
    Checks.notNull(userId, LearningContentMessages.Fields.USER_ID);
    Checks.notNull(timeZone, LearningContentMessages.Fields.TIME_ZONE);
    if (timeZone.isBlank()) {
      throw new IllegalArgumentException(
          CommonMessages.MUST_NOT_BE_BLANK.formatted(LearningContentMessages.Fields.TIME_ZONE));
    }
    if (sentenceCardsPerDay < 0 || sentenceCardsPerDay > MAX_SENTENCE_CARDS_PER_DAY) {
      throw new IllegalArgumentException(
          LearningContentMessages.SENTENCE_CARDS_PER_DAY_OUT_OF_RANGE);
    }
    if (currentStreak < 0 || longestStreak < currentStreak) {
      throw new IllegalArgumentException(LearningContentMessages.STREAK_BOUNDS_INVALID);
    }
    Checks.notNull(createdAt, LearningContentMessages.Fields.CREATED_AT);
    Checks.notNull(updatedAt, LearningContentMessages.Fields.UPDATED_AT);
  }

  public static VideoLearner draft(final Long userId, final Instant now) {
    return new VideoLearner(
        null,
        userId,
        DEFAULT_TIME_ZONE,
        DEFAULT_SENTENCE_CARDS_AUTOMATIC,
        DEFAULT_SENTENCE_CARDS_PER_DAY,
        0,
        0,
        null,
        now,
        now,
        1L);
  }

  public VideoLearner withTimeZone(final String nextTimeZone, final Instant now) {
    return new VideoLearner(
        id,
        userId,
        nextTimeZone,
        sentenceCardsAutomatic,
        sentenceCardsPerDay,
        currentStreak,
        longestStreak,
        lastStudyDate,
        createdAt,
        now,
        version + 1);
  }

  public VideoLearner withSentenceCards(
      final boolean automatic, final int perDay, final Instant now) {
    return new VideoLearner(
        id,
        userId,
        timeZone,
        automatic,
        perDay,
        currentStreak,
        longestStreak,
        lastStudyDate,
        createdAt,
        now,
        version + 1);
  }
}
