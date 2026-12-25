package io.trellis.assessment.application.livechallenge.usecase.reading;

import io.trellis.assessment.api.dto.LiveChallengeState;

public record ListLiveChallengesQuery(
    String classId, LiveChallengeState state, int first, String after) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = 100;

  public ListLiveChallengesQuery {
    first = Math.clamp(first, 1, MAX_FIRST);
  }
}
