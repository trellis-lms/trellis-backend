/*
 * Ported from ts-fsrs 6.0.1 (https://github.com/open-spaced-repetition/ts-fsrs), MIT License,
 * Copyright (c) 2026 Open Spaced Repetition, and from @open-spaced-repetition/srs-kit 1.0.1,
 * BSD 3-Clause License, Copyright (c) 2026, Open Spaced Repetition contributors. See NOTICE.txt.
 */
package io.trellis.learningcontent.domain.review.fsrs;

import io.trellis.learningcontent.api.error.LearningContentMessages;
import io.trellis.learningcontent.domain.review.fsrs.FsrsModel.MemoryState;
import io.trellis.learningcontent.domain.review.model.CardSchedule;
import io.trellis.learningcontent.domain.review.model.CardState;
import io.trellis.learningcontent.domain.review.model.Rating;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * One answer through the scheduler that {@code DefaultScheduler({version: "FSRS-6", ...})} builds
 * in ts-fsrs 6.0.1, with the settings of {@link FsrsParameters}. The JavaScript runs a middleware
 * chain (desired retention, fuzz, stats, scheduled days, learning steps, maximum interval,
 * monotonic interval); with fuzz off and no model override its net effect is the sequence below,
 * step for step. Days between answers are whole UTC calendar days, as with {@code fractionalDays =
 * false}.
 *
 * <p>Pure: the schedule in is never changed, and {@code now} is the only clock.
 */
public final class FsrsScheduler {
  private static final double MS_PER_DAY = 86_400_000;
  private static final double SECONDS_PER_DAY = 86_400;
  private static final double SECONDS_PER_MINUTE = 60;
  private static final double MINUTES_PER_DAY = 1_440;
  private static final double HARD_STEP_FACTOR = 1.5;

  private FsrsScheduler() {}

  /**
   * The schedule after {@code rating} at {@code now} (millisecond precision, as in the browser).
   */
  public static CardSchedule review(
      final CardSchedule schedule, final Rating rating, final Instant now) {
    return new Answer(schedule, now.truncatedTo(ChronoUnit.MILLIS)).rate(rating);
  }

  /** What each of the four buttons would do now, computed before any is pressed. */
  public static Map<Rating, CardSchedule> preview(final CardSchedule schedule, final Instant now) {
    final Map<Rating, CardSchedule> previews = new EnumMap<>(Rating.class);
    for (final Rating rating : Rating.values()) {
      previews.put(rating, review(schedule, rating, now));
    }
    return previews;
  }

  /** The learning step a grade moves to, and its delay. */
  private record Step(double minutes, int nextStep) {}

  /** One answer's prepared inputs: the memory before it, the elapsed days and the steps. */
  private static final class Answer {
    private final CardSchedule card;
    private final Instant now;
    private final double elapsedDays;
    private final double retrievability;
    private final Map<Rating, Step> steps;
    private final Map<Rating, Double> stepIntervals = new EnumMap<>(Rating.class);
    private final boolean hasSteps;
    private final Map<Rating, MemoryState> memoryByRating = new EnumMap<>(Rating.class);

    Answer(final CardSchedule card, final Instant now) {
      this.card = card;
      this.now = now;
      this.elapsedDays = card.state() == CardState.NEW ? 0 : elapsedDays(card, now);
      this.retrievability = FsrsModel.forgettingCurve(elapsedDays, card.stability());
      final List<Double> stepList = stepListOf(card.state());
      this.hasSteps = !stepList.isEmpty();
      this.steps = learningSteps(stepList, card.state(), card.learningStep());
      for (final Map.Entry<Rating, Step> entry : steps.entrySet()) {
        final double minutes =
            Math.round(Math.max(0, entry.getValue().minutes()) * SECONDS_PER_MINUTE)
                / SECONDS_PER_MINUTE;
        if (minutes > 0) {
          stepIntervals.put(entry.getKey(), minutes / MINUTES_PER_DAY);
        }
      }
    }

    CardSchedule rate(final Rating rating) {
      final MemoryState memory = step(rating);
      double scheduledDays = monotonic(rating, interval(rating));
      scheduledDays = Math.min(scheduledDays, FsrsParameters.MAXIMUM_INTERVAL_DAYS);
      final Double stepInterval = stepIntervals.get(rating);
      if (stepInterval != null) {
        scheduledDays = stepInterval;
      }

      CardState state = CardState.REVIEW;
      int learningStep = 0;
      if (scheduledDays < FsrsParameters.GRADUATING_INTERVAL_DAYS) {
        state = nextLearningState(card.state());
        final Step step = stepInterval == null ? null : steps.get(rating);
        if (step != null) {
          learningStep = Math.max(0, step.nextStep());
        }
      }
      final boolean lapse = rating == Rating.AGAIN && card.state() == CardState.REVIEW;
      final long dueMillis = (long) (now.toEpochMilli() + scheduledDays * MS_PER_DAY);

      return new CardSchedule(
          state,
          Instant.ofEpochMilli(dueMillis),
          memory.stability(),
          memory.difficulty(),
          card.reps() + 1,
          lapse ? card.lapses() + 1 : card.lapses(),
          learningStep,
          (int) Math.floor(Math.max(0, scheduledDays)),
          now);
    }

    private MemoryState step(final Rating rating) {
      return memoryByRating.computeIfAbsent(
          rating,
          r ->
              FsrsModel.nextState(
                  new MemoryState(card.stability(), card.difficulty()),
                  elapsedDays,
                  r.getGrade(),
                  retrievability));
    }

    /** The interval of one grade once the learning steps and graduation have had their say. */
    private double interval(final Rating rating) {
      final Double stepInterval = stepIntervals.get(rating);
      if (stepInterval != null) {
        return stepInterval;
      }
      final double model =
          FsrsModel.nextInterval(step(rating).stability(), FsrsParameters.DESIRED_RETENTION);
      if (rating == Rating.AGAIN || !hasSteps) {
        return model;
      }
      return Math.max(model, FsrsParameters.GRADUATING_INTERVAL_DAYS);
    }

    /** A better rating never gets a shorter interval than a worse one. */
    private double monotonic(final Rating rating, final double scheduledDays) {
      return switch (rating) {
        case AGAIN -> scheduleDay(new double[] {scheduledDays});
        case HARD -> scheduleDay(new double[] {interval(Rating.AGAIN), scheduledDays});
        case GOOD ->
            scheduleDay(
                new double[] {interval(Rating.AGAIN), interval(Rating.HARD), scheduledDays});
        case EASY ->
            scheduleDay(
                new double[] {
                  interval(Rating.AGAIN),
                  interval(Rating.HARD),
                  interval(Rating.GOOD),
                  scheduledDays
                });
      };
    }
  }

  /** {@code calculateScheduleDay} of ts-fsrs. */
  static double scheduleDay(final double[] candidates) {
    Double scheduledDay = null;
    double subDay = candidates[0];
    for (int index = 0; index < candidates.length; index++) {
      final double interval = candidates[index];
      if (interval >= 1) {
        scheduledDay =
            Math.min(
                scheduledDay == null ? interval : Math.max(interval, scheduledDay + 1),
                FsrsParameters.MAXIMUM_INTERVAL_DAYS);
      } else if (scheduledDay == null && index > 0) {
        final double raised = Math.max(interval, subDay);
        subDay =
            subDay > 0
                    && toSeconds(interval) >= toSeconds(candidates[index - 1])
                    && toSeconds(raised) == toSeconds(subDay)
                ? subDay + 1 / SECONDS_PER_DAY
                : raised;
      }
    }
    return scheduledDay == null ? subDay : scheduledDay;
  }

  private static long toSeconds(final double days) {
    return Math.round(days * SECONDS_PER_DAY);
  }

  private static double elapsedDays(final CardSchedule card, final Instant now) {
    final Instant previous = card.lastReviewedAt() == null ? card.dueAt() : card.lastReviewedAt();
    final long days =
        ChronoUnit.DAYS.between(
            LocalDate.ofInstant(previous, ZoneOffset.UTC),
            LocalDate.ofInstant(now, ZoneOffset.UTC));
    if (days < 0) {
      throw new IllegalArgumentException(LearningContentMessages.REVIEW_BEFORE_LAST_ANSWER);
    }
    return days;
  }

  private static List<Double> stepListOf(final CardState state) {
    return state == CardState.RELEARNING || state == CardState.REVIEW
        ? FsrsParameters.RELEARNING_STEP_MINUTES
        : FsrsParameters.LEARNING_STEP_MINUTES;
  }

  /** {@code calculateLearningSteps} of ts-fsrs. */
  private static Map<Rating, Step> learningSteps(
      final List<Double> stepList, final CardState state, final int learningStep) {
    final Map<Rating, Step> result = new EnumMap<>(Rating.class);
    if (stepList.isEmpty() || learningStep >= stepList.size()) {
      return result;
    }
    if (state == CardState.REVIEW) {
      result.put(Rating.AGAIN, new Step(stepList.get(Math.max(0, learningStep)), 0));
      return result;
    }

    final double first = stepList.get(0);
    final Double second = stepList.size() > 1 ? stepList.get(1) : null;
    final double hard = second == null ? first * HARD_STEP_FACTOR : (first + second) / 2;
    result.put(Rating.AGAIN, new Step(first, 0));
    result.put(Rating.HARD, new Step(hard, learningStep));
    if (learningStep + 1 < stepList.size()) {
      final double next =
          learningStep == 0 && second != null ? second : stepList.get(learningStep + 1);
      if (next > 0) {
        result.put(Rating.GOOD, new Step(next, learningStep + 1));
      }
    }
    return result;
  }

  private static CardState nextLearningState(final CardState state) {
    return switch (state) {
      case NEW -> CardState.LEARNING;
      case REVIEW -> CardState.RELEARNING;
      default -> state;
    };
  }
}
