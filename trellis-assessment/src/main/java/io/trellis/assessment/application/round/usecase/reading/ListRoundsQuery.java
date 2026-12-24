package io.trellis.assessment.application.round.usecase.reading;

import io.trellis.assessment.api.dto.RoundState;

public record ListRoundsQuery(
    RoundState state, String classId, String questionSetId, String query, int first, String after) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = 100;

  public ListRoundsQuery {
    first = Math.clamp(first, 1, MAX_FIRST);
    query = query == null || query.isBlank() ? null : query.strip();
  }
}
