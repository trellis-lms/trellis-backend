package io.trellis.classroom.application.teachingclass.port;

import io.trellis.classroom.application.teachingclass.view.ClassCounts;
import io.trellis.classroom.application.teachingclass.view.ClassListItemView;
import io.trellis.classroom.application.teachingclass.view.ClassTotalsView;
import io.trellis.common.page.CursorPage;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;

public interface TeachingClassQueries {
  /** The owner's classes, newest first, each with its counts. */
  CursorPage<ClassListItemView> pageOwnedBy(
      Long ownerId, ClassFilter filter, String after, int limit, Instant now);

  ClassTotalsView totalsOf(Long ownerId, Instant now);

  /** Counts of the given classes; a class with nothing to count is absent. */
  Map<Long, ClassCounts> countsOf(Collection<Long> classIds, Instant now);
}
