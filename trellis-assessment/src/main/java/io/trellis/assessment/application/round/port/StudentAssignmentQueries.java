package io.trellis.assessment.application.round.port;

import io.trellis.assessment.api.AssignmentPlace;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The rounds one student sees, filtered, ordered and counted in the database. Who sees a round and
 * which group it is in are decided as the student's line about it decides them.
 */
public interface StudentAssignmentQueries {
  /**
   * @param joinedAt when the student joined each class they are an active member of
   * @param teacherIds the owners of those classes
   */
  record Scope(long studentId, Map<Long, Instant> joinedAt, Set<Long> teacherIds, Instant now) {}

  /** At most {@code limit + 1} rounds after {@code after}, soonest first. */
  List<AssignmentPlace> places(
      Scope scope, AssignmentGroup group, AssignmentPlace after, int limit);

  Map<AssignmentGroup, Long> counts(Scope scope);

  /** The rounds with a handed-in paper, newest hand-in first, a page at a time. */
  CursorPage<HandInPlace> handIns(Scope scope, String after, int limit);

  /** Every round with a handed-in paper. */
  List<Long> handedInRoundIds(Scope scope);
}
