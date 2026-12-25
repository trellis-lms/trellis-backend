package io.trellis.assessment.application.gradebook.port;

import io.trellis.assessment.domain.round.model.Taker;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What is known about the people in a teacher's seats, handed to the statement.
 *
 * @param sortNames every candidate seat, with the text the rows are ordered by
 * @param memberships active places of the students among them in the teacher's classes
 * @param matched the seats the search text found, or null when there is none
 */
public record GradebookScope(
    Long ownerId, Map<Taker, String> sortNames, List<Membership> memberships, Set<Taker> matched) {

  /**
   * @param classRank the class's place among the teacher's classes by name
   */
  public record Membership(Long classId, Long studentId, long classRank) {}
}
