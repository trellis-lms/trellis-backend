package io.trellis.assessment.domain.round.model;

import java.util.List;

/**
 * The seats a teacher's command names, as sent: students and guests are numbered apart, so they
 * come in two lists.
 */
public record ChosenSeats(List<String> studentIds, List<String> guestIds) {

  public ChosenSeats {
    studentIds = studentIds == null ? List.of() : List.copyOf(studentIds);
    guestIds = guestIds == null ? List.of() : List.copyOf(guestIds);
  }

  public static ChosenSeats student(final String id) {
    return new ChosenSeats(List.of(id), null);
  }

  public static ChosenSeats guest(final String id) {
    return new ChosenSeats(null, List.of(id));
  }

  public boolean isEmpty() {
    return studentIds.isEmpty() && guestIds.isEmpty();
  }
}
