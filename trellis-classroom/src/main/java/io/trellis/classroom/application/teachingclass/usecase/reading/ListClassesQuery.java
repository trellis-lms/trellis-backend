package io.trellis.classroom.application.teachingclass.usecase.reading;

public record ListClassesQuery(boolean archived, String query, int first, String after) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = 100;

  public ListClassesQuery {
    first = Math.clamp(first, 1, MAX_FIRST);
    query = query == null || query.isBlank() ? null : query.strip();
  }
}
