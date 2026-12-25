package io.trellis.learningcontent.application.videolesson.port;

import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.util.List;

/** Filters, orders and cuts the roster of one assignment in the database. */
public interface AssignmentStudentQueries {
  /**
   * A student of the roster. Names and most of what a status follows from are owned by other
   * modules, so both come with the student.
   *
   * @param sortName the name as it is searched and ordered
   */
  record Seat(long studentId, String sortName, RosterStatus status) {}

  /**
   * The ids of one page, by sort name then student id.
   *
   * @param text searched in the sort names, already folded as they are; null for no search
   * @param status null for every status
   */
  CursorPage<Long> page(
      List<Seat> seats, String text, RosterStatus status, String after, int limit);
}
