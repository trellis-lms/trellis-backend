package io.trellis.classroom.application.teachingclass.usecase.reading;

public record ListInvitesQuery(int first, String after) {
  public static final int DEFAULT_FIRST = 50;
  public static final int MAX_FIRST = 200;

  public ListInvitesQuery {
    first = Math.clamp(first, 1, MAX_FIRST);
  }
}
