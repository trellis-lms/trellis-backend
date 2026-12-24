/*
 * Ported from ts-fsrs 6.0.1 (https://github.com/open-spaced-repetition/ts-fsrs), MIT License,
 * Copyright (c) 2026 Open Spaced Repetition. See NOTICE.txt.
 */
package io.trellis.learningcontent.domain.review.fsrs;

import java.util.List;

/**
 * The scheduler settings, fixed for Release 1 and equal to the web's {@code FSRS_SETTINGS}: the
 * shared vectors in {@code contracts/testdata/fsrs-6.json} are generated with the same values.
 */
public final class FsrsParameters {
  /** Stored on every log row; a later change gets a new string and never reschedules history. */
  public static final String ALGORITHM_VERSION = "fsrs-6/ts-fsrs-6.0.1";

  public static final double DESIRED_RETENTION = 0.9;
  public static final int MAXIMUM_INTERVAL_DAYS = 365;
  public static final List<Double> LEARNING_STEP_MINUTES = List.of(1.0, 10.0);
  public static final List<Double> RELEARNING_STEP_MINUTES = List.of(10.0);
  public static final double GRADUATING_INTERVAL_DAYS = 1;

  /** The FSRS-6 default weights of ts-fsrs 6.0.1. */
  static final double[] WEIGHTS = {
    0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666, 0.796, 1.4835,
    0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542
  };

  static final double STABILITY_MIN = 0.001;
  static final double STABILITY_MAX = 36_500;
  static final double DIFFICULTY_MIN = 1;
  static final double DIFFICULTY_MAX = 10;

  private FsrsParameters() {}
}
