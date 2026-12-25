package io.trellis.classroom.application.teachingclass.port;

import io.trellis.common.page.CursorPage;
import java.util.List;

/** Filters, orders and cuts the classmates of one class in the database. */
public interface ClassmateQueries {
  /**
   * A place in the class. Names are owned by identity, so they come with the place.
   *
   * @param sortName the name as it is searched and ordered
   */
  record Seat(long memberId, String sortName) {}

  /**
   * The member ids of one page, by sort name then member id.
   *
   * @param text searched in the sort names, already folded as they are; null for no search
   */
  CursorPage<Long> page(List<Seat> seats, String text, String after, int limit);
}
