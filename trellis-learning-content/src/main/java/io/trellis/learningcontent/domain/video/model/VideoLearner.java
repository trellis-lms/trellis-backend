package io.trellis.learningcontent.domain.video.model;

import io.trellis.common.error.CommonMessages;
import io.trellis.common.validation.Checks;
import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import io.trellis.learningcontent.domain.video.value.StudyTimeZones;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * The signed-in learner of the video study feature, mapped 1-1 to a user ({@code userId}: the id of
 * the {@code users} row, which is also the decimal {@code Actor.id()}). Owns study time zone, the
 * daily minutes goal and the sentence card settings of review without coupling this module to
 * {@code trellis-identity}. The daily card limits of review are fixed ({@code ReviewLimits}) and
 * the streak is read from the answers, so neither is stored.
 */
public record VideoLearner(
    Long id,
    Long userId,
    String timeZone,
    boolean sentenceCardsAutomatic,
    int sentenceCardsPerDay,
    int dailyGoalMinutes,
    Instant createdAt,
    Instant updatedAt,
    long version) {
  public static final String AGGREGATE_TYPE = "VideoLearner";
  public static final String DEFAULT_TIME_ZONE = StudyTimeZones.DEFAULT;
  public static final boolean DEFAULT_SENTENCE_CARDS_AUTOMATIC = true;
  public static final int DEFAULT_SENTENCE_CARDS_PER_DAY = 5;
  public static final int MAX_SENTENCE_CARDS_PER_DAY = 20;
  public static final int DEFAULT_DAILY_GOAL_MINUTES = 15;
  public static final int MIN_DAILY_GOAL_MINUTES = 5;
  public static final int MAX_DAILY_GOAL_MINUTES = 240;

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
    if (dailyGoalMinutes < MIN_DAILY_GOAL_MINUTES || dailyGoalMinutes > MAX_DAILY_GOAL_MINUTES) {
      throw new IllegalArgumentException(LearningContentMessages.DAILY_GOAL_MINUTES_OUT_OF_RANGE);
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
        DEFAULT_DAILY_GOAL_MINUTES,
        now,
        now,
        1L);
  }

  /**
   * This learner with a zone that Java and SQL read the same way: a stored zone outside {@link
   * StudyTimeZones} is read as the default. It is not a change of the learner, so the version stays
   * and the row keeps what it holds.
   */
  public VideoLearner withSupportedTimeZone() {
    if (StudyTimeZones.isSupported(timeZone)) {
      return this;
    }
    return new VideoLearner(
        id,
        userId,
        DEFAULT_TIME_ZONE,
        sentenceCardsAutomatic,
        sentenceCardsPerDay,
        dailyGoalMinutes,
        createdAt,
        updatedAt,
        version);
  }

  public ZoneId zone() {
    return StudyTimeZones.zoneOf(timeZone);
  }

  /** The learner's study day that holds {@code instant}. */
  public LocalDate studyDayAt(final Instant instant) {
    return StudyDay.of(instant, zone());
  }

  /** When the learner's study day after the one holding {@code instant} begins. */
  public Instant nextStudyDayStart(final Instant instant) {
    return StudyDay.nextStart(instant, zone());
  }

  public VideoLearner withTimeZone(final String nextTimeZone, final Instant now) {
    return new VideoLearner(
        id,
        userId,
        nextTimeZone,
        sentenceCardsAutomatic,
        sentenceCardsPerDay,
        dailyGoalMinutes,
        createdAt,
        now,
        version + 1);
  }

  public VideoLearner withStudySettings(
      final boolean automatic, final int perDay, final int goalMinutes, final Instant now) {
    return new VideoLearner(
        id, userId, timeZone, automatic, perDay, goalMinutes, createdAt, now, version + 1);
  }
}
