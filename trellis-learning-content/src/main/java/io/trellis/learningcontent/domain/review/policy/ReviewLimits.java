package io.trellis.learningcontent.domain.review.policy;

import java.time.Duration;

/** The fixed daily limits and queue shape of review in Release 1, as the web's constants. */
public final class ReviewLimits {
  public static final int NEW_PER_DAY = 10;
  public static final int REVIEWS_PER_DAY = 100;

  /** "Learn more new words": one extra batch of new cards and new sentences. */
  public static final int EXTRA_NEW = 20;

  public static final int BATCH_SIZE = 20;

  /** One new card after this many due ones, so a batch is not all new words at the end. */
  public static final int NEW_CARD_EVERY = 4;

  /** Learning cards a queue reads at most; a learner never has this many in steps at once. */
  public static final int LEARNING_READ_MAX = 1_000;

  /** A learning card due within this window is shown now instead of waiting out a short step. */
  public static final Duration LEARN_AHEAD = Duration.ofMinutes(20);

  /** A card whose interval has reached this many days counts as mature, or "known". */
  public static final int MATURE_INTERVAL_DAYS = 21;

  /** A card with this many lapses or more is "often forgotten". */
  public static final int FORGETFUL_LAPSES = 3;

  public static final int FORECAST_MAX_DAYS = 60;
  public static final int MAX_DURATION_MS = 300_000;

  /** Retention is measured over this many study days, today included. */
  public static final int RETENTION_DAYS = 30;

  /** The median answer time reads at most this many of the newest answers. */
  public static final int MEDIAN_ANSWERS_READ = 200;

  /** What a card is expected to take before the learner has answered any. */
  public static final Duration DEFAULT_ANSWER_TIME = Duration.ofSeconds(10);

  private ReviewLimits() {}
}
