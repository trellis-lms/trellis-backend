package io.trellis.assessment.domain.round.model;

import io.trellis.assessment.api.error.AssessmentMessages;

/**
 * Who holds a seat in a round: a student with an account, or a guest who came through the round's
 * link. Exactly one of the two ids is set.
 */
public record Taker(Long studentId, Long guestId) {

  public Taker {
    if ((studentId == null) == (guestId == null)) {
      throw new IllegalArgumentException(AssessmentMessages.TAKER_ONE_ID);
    }
  }

  public static Taker student(final Long studentId) {
    return new Taker(studentId, null);
  }

  public static Taker guest(final Long guestId) {
    return new Taker(null, guestId);
  }

  /** The inverse of {@link #seatKey()}. */
  public static Taker ofSeatKey(final long seatKey) {
    return seatKey > 0 ? student(seatKey) : guest(-seatKey);
  }

  public boolean isGuest() {
    return guestId != null;
  }

  /**
   * One number per seat, for a list that orders, pages or matches by seat: a student's id, a
   * guest's id negated. The SQL form is {@code COALESCE(student_id, -guest_id)}.
   */
  public long seatKey() {
    return guestId == null ? studentId : -guestId;
  }

  /** The id of whichever it is, for a message to the round's teacher. */
  public String idText() {
    return Long.toString(guestId == null ? studentId : guestId);
  }

  /** The student id as responses carry it; null for a guest. */
  public String studentIdText() {
    return studentId == null ? null : studentId.toString();
  }
}
