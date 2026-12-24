package io.trellis.assessment.application.gradebook.port;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the other modules know about a teacher's students, handed to the statement.
 *
 * @param sortNames every candidate student, with the text the rows are ordered by
 * @param memberships active places of those students in the teacher's classes
 * @param matched the students the search text found, or null when there is none
 */
public record GradebookScope(
    Long ownerId, Map<Long, String> sortNames, List<Membership> memberships, Set<Long> matched) {

  /**
   * @param classRank the class's place among the teacher's classes by name
   */
  public record Membership(Long classId, Long studentId, long classRank) {}
}
