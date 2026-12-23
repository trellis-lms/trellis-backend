package io.trellis.classroom.application.teachingclass.usecase.reading;

public record ListMembersQuery(boolean includeRemoved, int first, String after) {
  public static final int DEFAULT_FIRST = 50;
  public static final int MAX_FIRST = 200;

  public ListMembersQuery {
    first = Math.clamp(first, 1, MAX_FIRST);
  }
}
