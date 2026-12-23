package io.trellis.assessment.application.questionset.usecase.reading;

public record ListQuestionSetsQuery(int first, String after) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = 100;

  public ListQuestionSetsQuery {
    first = Math.clamp(first, 1, MAX_FIRST);
  }
}
