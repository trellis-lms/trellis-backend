package io.trellis.assessment.application.selfstudy.usecase.reading;

public record ListPracticeSetsQuery(int first, String after, String search) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = 100;

  public ListPracticeSetsQuery {
    first = Math.clamp(first, 1, MAX_FIRST);
    search = search == null || search.isBlank() ? null : search.strip();
  }
}
